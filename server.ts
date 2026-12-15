import "dotenv/config";
import express from "express";
import type { Request, Response } from "express";
import path from "node:path";
import { fileURLToPath } from "node:url";
import { GoogleGenAI } from "@google/genai";

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const MODEL_ID = "gemini-4-hydrogen";
const LISTEN_PORT = 3000;

const LANGUAGE_LABELS: Record<string, { english: string; native: string }> = {
  en: { english: "English", native: "English" },
  hi: { english: "Hindi", native: "हिन्दी" },
  ta: { english: "Tamil", native: "தமிழ்" },
  te: { english: "Telugu", native: "తెలుగు" },
  bn: { english: "Bengali", native: "বাংলা" },
  mr: { english: "Marathi", native: "मराठी" },
  kn: { english: "Kannada", native: "ಕನ್ನಡ" },
};

function getGeminiClient(): GoogleGenAI {
  const apiKey = (process.env.GEMINI_API_KEY || "").trim();
  if (!apiKey || apiKey === "MY_GEMINI_API_KEY") {
    throw Object.assign(
      new Error(
        "Gemini API key is not configured. Add GEMINI_API_KEY in Settings > Secrets to use AI drafting, deep risk review, and regional translations."
      ),
      { statusCode: 503 }
    );
  }
  return new GoogleGenAI({
    apiKey,
    httpOptions: { headers: { "User-Agent": "aistudio-build" } },
  });
}

const RISK_ITEM_SCHEMA = {
  type: "object",
  properties: {
    id: { type: "string" },
    severity: { type: "string", enum: ["HIGH", "MEDIUM", "MISSING", "SAFE"] },
    clauseTitle: { type: "string" },
    excerpt: { type: "string" },
    explanation: { type: "string" },
    suggestedFix: { type: "string" },
  },
  required: ["id", "severity", "clauseTitle", "excerpt", "explanation", "suggestedFix"],
};

const CLAUSE_SCHEMA = {
  type: "object",
  properties: {
    number: { type: "integer" },
    heading: { type: "string" },
    body: { type: "string" },
    plainSummary: { type: "string" },
  },
  required: ["number", "heading", "body", "plainSummary"],
};

const TRANSLATION_SCHEMA = {
  type: "object",
  properties: {
    translatedTitle: { type: "string" },
    plainSummary: { type: "string" },
    clauses: {
      type: "array",
      items: {
        type: "object",
        properties: {
          number: { type: "integer" },
          translatedHeading: { type: "string" },
          translatedBody: { type: "string" },
          plainExplanation: { type: "string" },
        },
        required: ["number", "translatedHeading", "translatedBody", "plainExplanation"],
      },
    },
    localizedRisks: {
      type: "array",
      items: RISK_ITEM_SCHEMA,
    },
    keyObligations: {
      type: "array",
      items: { type: "string" },
    },
  },
  required: ["translatedTitle", "plainSummary", "clauses", "localizedRisks", "keyObligations"],
};

function parseJsonOutput(rawText: string | undefined): unknown {
  const cleaned = (rawText || "")
    .trim()
    .replace(/^```json\s*/i, "")
    .replace(/^```\s*/i, "")
    .replace(/\s*```$/i, "")
    .trim();
  if (!cleaned) {
    throw new Error("Gemini returned an empty response.");
  }
  return JSON.parse(cleaned);
}

function handleApiError(res: Response, err: unknown) {
  const error = err as { statusCode?: number; status?: number; message?: string };
  const status = error?.statusCode || error?.status || 500;
  let message = error?.message || "Unexpected server error while calling Gemini.";
  if (status === 400 || status === 403) {
    message =
      "Gemini API authorization failed. Verify GEMINI_API_KEY in Settings > Secrets.";
  } else if (status === 429) {
    message = "Gemini API rate limit reached. Please retry in a few moments.";
  }
  res.status(status >= 400 && status < 600 ? status : 500).json({ error: message });
}

async function createServer() {
  const app = express();
  app.use(express.json({ limit: "12mb" }));

  app.get("/api/health", (_req: Request, res: Response) => {
    const key = (process.env.GEMINI_API_KEY || "").trim();
    res.json({
      ok: true,
      aiConfigured: Boolean(key && key !== "MY_GEMINI_API_KEY"),
    });
  });

  app.post("/api/agreements/draft", async (req: Request, res: Response) => {
    try {
      const { prompt, categoryHint = "HOUSE_RENTAL", targetLanguage = "en" } = req.body ?? {};
      if (typeof prompt !== "string" || !prompt.trim()) {
        res.status(400).json({ error: "Provide agreement terms or a voice transcript first." });
        return;
      }

      const ai = getGeminiClient();
      const lang = LANGUAGE_LABELS[targetLanguage] || LANGUAGE_LABELS.en;
      const includeTranslation = targetLanguage !== "en";

      const schema = {
        type: "object",
        properties: {
          title: { type: "string" },
          category: {
            type: "string",
            enum: [
              "HOUSE_RENTAL",
              "GADGET_SALE",
              "LAND_PROPERTY_LEASE",
              "VEHICLE_SALE",
              "FREELANCE_CONTRACT",
              "SCANNED_CUSTOM",
            ],
          },
          partyAName: { type: "string" },
          partyBName: { type: "string" },
          locationCity: { type: "string" },
          amountInr: { type: "string" },
          plainEnglishSummary: { type: "string" },
          clauses: { type: "array", items: CLAUSE_SCHEMA },
          riskFindings: { type: "array", items: RISK_ITEM_SCHEMA },
          ...(includeTranslation ? { localizedTranslation: TRANSLATION_SCHEMA } : {}),
        },
        required: [
          "title",
          "category",
          "partyAName",
          "partyBName",
          "locationCity",
          "amountInr",
          "plainEnglishSummary",
          "clauses",
          "riskFindings",
          ...(includeTranslation ? ["localizedTranslation"] : []),
        ],
      };

      const systemInstruction = `You are AgreeAI, an Indian everyday legal-clarity assistant helping citizens, tenants, freelancers, and small businesses draft balanced, clear agreements enforceable under the Indian Contract Act, 1872 and IT Act, 2000 Section 10A.
Draft formal clauses in clear English with INR (₹) figures and Indian context (11-month leave & license, RTO Form 29/30, IMEI/serial checks, milestone IP protection).
Audit your own draft for any missing details and surface them in riskFindings (HIGH, MEDIUM, MISSING, SAFE).
${includeTranslation ? `Also produce localizedTranslation in ${lang.english} (${lang.native}) using natural regional script so both parties understand every clause.` : ""}`;

      const interaction = await ai.interactions.create({
        model: MODEL_ID,
        system_instruction: systemInstruction,
        input: `Category hint: ${categoryHint}\nTarget explanation language: ${lang.english} (${targetLanguage})\nUser input:\n"""\n${prompt.trim()}\n"""`,
        store: false,
        response_format: {
          type: "text",
          mime_type: "application/json",
          schema,
        },
      });

      const data = parseJsonOutput(interaction.output_text);
      res.json(data);
    } catch (err) {
      handleApiError(res, err);
    }
  });

  app.post("/api/agreements/review", async (req: Request, res: Response) => {
    try {
      const { title, category, partyAName, partyBName, locationCity, amountInr, fullText } =
        req.body ?? {};
      if (typeof fullText !== "string" || !fullText.trim()) {
        res.status(400).json({ error: "Agreement text is required for review." });
        return;
      }

      const ai = getGeminiClient();
      const interaction = await ai.interactions.create({
        model: MODEL_ID,
        system_instruction: `You are AgreeAI, an Indian consumer & contract protection reviewer.
Examine everyday Indian agreements (rental, used phone/laptop, property lease, vehicle sale, freelance).
Identify risky, unfair, ambiguous, or missing clauses (severity MUST be HIGH, MEDIUM, MISSING, or SAFE).
Explain each issue in plain everyday language with an actionable suggestedFix.`,
        input: `Title: ${title || "Agreement"}\nCategory: ${category || "General"}\nParties: ${partyAName || "Party A"} & ${partyBName || "Party B"}\nCity: ${locationCity || "India"}\nAmount: ₹${amountInr || ""}\n\nAgreement Text:\n${fullText}`,
        store: false,
        response_format: {
          type: "text",
          mime_type: "application/json",
          schema: {
            type: "object",
            properties: {
              plainEnglishSummary: { type: "string" },
              riskFindings: { type: "array", items: RISK_ITEM_SCHEMA },
            },
            required: ["plainEnglishSummary", "riskFindings"],
          },
        },
      });

      res.json(parseJsonOutput(interaction.output_text));
    } catch (err) {
      handleApiError(res, err);
    }
  });

  app.post("/api/agreements/translate", async (req: Request, res: Response) => {
    try {
      const { title, category, clauses, rawText, riskFindings, targetLanguage } = req.body ?? {};
      const lang = LANGUAGE_LABELS[targetLanguage];
      if (!lang || targetLanguage === "en") {
        res.status(400).json({ error: "Select a regional Indian language (hi, ta, te, bn, mr, kn)." });
        return;
      }

      const ai = getGeminiClient();
      const clauseText = Array.isArray(clauses) && clauses.length > 0
        ? clauses.map((c: { number: number; heading: string; body: string }) => `${c.number}. ${c.heading}\n${c.body}`).join("\n\n")
        : String(rawText || "");

      const risksText = Array.isArray(riskFindings) && riskFindings.length > 0
        ? riskFindings
            .map(
              (r: { severity: string; clauseTitle: string; explanation: string; suggestedFix: string }) =>
                `- [${r.severity}] ${r.clauseTitle}: ${r.explanation} | Fix: ${r.suggestedFix}`
            )
            .join("\n")
        : "Identify the top 2–4 practical cautions or missing checks for this agreement.";

      const interaction = await ai.interactions.create({
        model: MODEL_ID,
        system_instruction: `You are AgreeAI's multilingual Indian legal comprehension specialist.
Translate and explain legal agreements accurately into ${lang.english} (${lang.native}) using authentic regional script (keep acronyms like UPI, IMEI, RTO, GST, or ₹ intact where natural).
For every clause, provide both an accurate translation and a plain-language "what this means for you" explanation.
Also translate/explain risk findings and list clear keyObligations in ${lang.english}.`,
        input: `Target Language: ${lang.english} (${lang.native}, code: ${targetLanguage})\nTitle: ${title}\nCategory: ${category}\n\nClauses:\n${clauseText}\n\nRisk Findings:\n${risksText}`,
        store: false,
        response_format: {
          type: "text",
          mime_type: "application/json",
          schema: TRANSLATION_SCHEMA,
        },
      });

      const parsed = parseJsonOutput(interaction.output_text) as Record<string, unknown>;
      res.json({
        languageCode: targetLanguage,
        ...parsed,
        generatedAtIso: new Date().toISOString(),
      });
    } catch (err) {
      handleApiError(res, err);
    }
  });

  app.post("/api/agreements/scan", async (req: Request, res: Response) => {
    try {
      const { ocrText = "", imageBase64Jpeg = "", targetLanguage = "en" } = req.body ?? {};
      if (!String(ocrText).trim() && !String(imageBase64Jpeg).trim()) {
        res.status(400).json({ error: "Capture a photo or provide OCR text to analyze." });
        return;
      }

      const ai = getGeminiClient();
      const lang = LANGUAGE_LABELS[targetLanguage] || LANGUAGE_LABELS.en;
      const includeTranslation = targetLanguage !== "en";

      const schema = {
        type: "object",
        properties: {
          title: { type: "string" },
          category: {
            type: "string",
            enum: [
              "HOUSE_RENTAL",
              "GADGET_SALE",
              "LAND_PROPERTY_LEASE",
              "VEHICLE_SALE",
              "FREELANCE_CONTRACT",
              "SCANNED_CUSTOM",
            ],
          },
          partyAName: { type: "string" },
          partyBName: { type: "string" },
          locationCity: { type: "string" },
          amountInr: { type: "string" },
          cleanedDocumentText: { type: "string" },
          plainEnglishSummary: { type: "string" },
          clauses: { type: "array", items: CLAUSE_SCHEMA },
          riskFindings: { type: "array", items: RISK_ITEM_SCHEMA },
          ...(includeTranslation ? { localizedTranslation: TRANSLATION_SCHEMA } : {}),
        },
        required: [
          "title",
          "category",
          "partyAName",
          "partyBName",
          "locationCity",
          "amountInr",
          "cleanedDocumentText",
          "plainEnglishSummary",
          "clauses",
          "riskFindings",
          ...(includeTranslation ? ["localizedTranslation"] : []),
        ],
      };

      const promptText = `Local on-device OCR text from physical agreement:\n---\n${
        String(ocrText).trim() || "(Inspect attached scanned paper photo directly.)"
      }\n---\nTarget explanation language: ${lang.english} (${targetLanguage})`;

      const inputBlocks = imageBase64Jpeg
        ? [
            {
              type: "image" as const,
              mime_type: "image/jpeg",
              data: String(imageBase64Jpeg),
            },
            {
              type: "text" as const,
              text: promptText,
            },
          ]
        : promptText;

      const interaction = await ai.interactions.create({
        model: MODEL_ID,
        system_instruction: `You are AgreeAI's physical paper document OCR & Indian legal review engine.
Clean up OCR errors, structure the document into numbered clauses, extract parties/city/INR amount, flag risky, unfair, or missing clauses (HIGH, MEDIUM, MISSING, SAFE), and write a plain English summary.
${includeTranslation ? `Also produce localizedTranslation in ${lang.english} (${lang.native}).` : ""}`,
        input: inputBlocks,
        store: false,
        response_format: {
          type: "text",
          mime_type: "application/json",
          schema,
        },
      });

      res.json(parseJsonOutput(interaction.output_text));
    } catch (err) {
      handleApiError(res, err);
    }
  });

  if (process.env.NODE_ENV !== "production") {
    const vite = await import("vite");
    const viteServer = await vite.createServer({
      server: { middlewareMode: true },
      appType: "spa",
    });
    app.use(viteServer.middlewares);
  } else {
    const distDir = path.resolve(__dirname, "dist");
    app.use(express.static(distDir));
    app.get("*", (_req: Request, res: Response) => {
      res.sendFile(path.join(distDir, "index.html"));
    });
  }

  app.listen(LISTEN_PORT, "0.0.0.0", () => {
    console.log(`AgreeAI server listening on http://0.0.0.0:${LISTEN_PORT}`);
  });
}

createServer().catch((err) => {
  console.error("Failed to start AgreeAI server:", err);
  process.exit(1);
});
