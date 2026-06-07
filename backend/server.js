/**
 * Milestone AI - Secure API Gateway & Gemini Proxy
 * Solution 1: Production-Ready Server-Side Key Management
 * 
 * This server securely keeps your GEMINI_API_KEY safe in a server environment, 
 * shielding it completely from reverse-engineering or APK de-compilation.
 */

const express = require('express');
const cors = require('cors');
const helmet = require('helmet');
const rateLimit = require('express-rate-limit');
const { GoogleGenerativeAI } = require('@google/generative-ai');
require('dotenv').config();

const app = express();
const PORT = process.env.PORT || 3000;

// Security and CORS middleware
app.use(helmet());
app.use(cors({
  origin: '*', // Define trusted client domains or "*" for native apps (restrict as needed)
}));
app.use(express.json());

// Initialize Gemini SDK securely using backend environment variable
const apiKey = process.env.GEMINI_API_KEY;
if (!apiKey) {
  console.warn("⚠️ WARNING: process.env.GEMINI_API_KEY is not configured! Please configure it in your production server environment variables.");
}
const genAI = new GoogleGenerativeAI(apiKey || 'DUMMY_KEY');

// Rate limiting middleware to handle scalability (max 100 requests per 15 mins per IP)
const apiLimiter = rateLimit({
  windowMs: 15 * 60 * 1000, // 15 minutes
  max: 100, 
  standardHeaders: true,
  legacyHeaders: false,
  message: { error: 'Too many requests from this IP, please try again later.' }
});
app.use('/api/', apiLimiter);

// Health check endpoint
app.get('/api/health', (req, res) => {
  res.status(200).json({ status: 'healthy', timestamp: new Date() });
});

/**
 * Endpoint 1: Generate Roadmap
 * POST /api/roadmap/generate
 */
app.post('/api/roadmap/generate', async (req, res) => {
  try {
    const { goal, durationMonths, notificationInterval } = req.body;
    
    if (!goal || !durationMonths || !notificationInterval) {
      return res.status(400).json({ error: 'Missing required parameters: goal, durationMonths, and notificationInterval are mandatory.' });
    }

    const milestoneCount = 
      notificationInterval === "Every day" ? durationMonths * 30 :
      notificationInterval === "Every 3 days" ? durationMonths * 10 :
      notificationInterval === "Weekly" ? durationMonths * 4 :
      notificationInterval === "Every 2 weeks" ? durationMonths * 2 :
      notificationInterval === "Monthly" ? durationMonths * 1 :
      durationMonths * 4;

    const systemPrompt = `You are an expert AI Learning Strategist and Roadmap Architect.
Your task is to analyze user goals and generate structured, actionable, and time-bound learning/achievement roadmaps.
ALWAYS respond in valid JSON matching the exact schema provided.
Never add markdown formatting, explanations, or extra text outside the JSON.
If a field is unknown, use null or reasonable defaults.
Adapt tone to be encouraging, professional, and precise.

JSON schema:
{
  "overview": {
    "ai_title": "string (a short, punchy, elegant title summarizing this learning roadmap, max 4 words)",
    "goal_summary": "string",
    "estimated_duration_weeks": int,
    "difficulty_level": "Beginner|Intermediate|Advanced",
    "expected_outcomes": ["string"]
  },
  "milestones": [
    {
      "id": "string",
      "title": "string",
      "description": "string",
      "resources": [
        {"type": "Course|Book|Video|Docs|Project", "title": "string", "url": "string"}
      ],
      "deliverables": ["string"],
      "estimated_week_offset": int,
      "status": "Not Started"
    }
  ]
}`;

    const userPrompt = `User Goal: "${goal}"
Target Duration (Months): ${durationMonths}
Notification Schedule: ${notificationInterval}
Calculated Milestone Count to Generate: ${milestoneCount}

You MUST generate EXACTLY ${milestoneCount} milestones in the "milestones" list corresponding to the schedule steps, from step 1 to ${milestoneCount}.
For each milestone, set "estimated_week_offset" to its 1-based sequential index (1, 2, 3... up to ${milestoneCount}) which represents the scheduled step sequence.
Generate roadmap following the exact JSON schema.`;

    const modelObj = genAI.getGenerativeModel({ 
      model: "gemini-3.5-flash",
      systemInstruction: systemPrompt
    });

    const result = await modelObj.generateContent({
      contents: [{ role: 'user', parts: [{ text: userPrompt }] }],
      generationConfig: {
        temperature: 0.3,
        responseMimeType: "application/json"
      }
    });

    const responseText = result.response.text();
    // Validate that it's parseable JSON before forwarding to client
    const jsonParsed = JSON.parse(responseText);
    res.status(200).json(jsonParsed);

  } catch (error) {
    console.error('Error generating roadmap:', error);
    res.status(500).json({ error: 'Failed to generate roadmap from server-side security proxy.', message: error.message });
  }
});

/**
 * Endpoint 2: Recommend realistic duration
 * POST /api/roadmap/recommend
 */
app.post('/api/roadmap/recommend', async (req, res) => {
  try {
    const { goal } = req.body;
    if (!goal) {
      return res.status(400).json({ error: 'Missing required parameter: goal' });
    }

    const systemPrompt = `Analyze user goal. Estimate realistic duration in months.
ALWAYS respond in valid JSON matching the exact schema provided.
Never wrap output in markdown tags. Return raw JSON.

JSON schema:
{"recommended_months": int, "reasoning": "string"}`;

    const modelObj = genAI.getGenerativeModel({
      model: "gemini-3.5-flash",
      systemInstruction: systemPrompt
    });

    const result = await modelObj.generateContent({
      contents: [{ role: 'user', parts: [{ text: `Goal: "${goal}"` }] }],
      generationConfig: {
        temperature: 0.2,
        responseMimeType: "application/json"
      }
    });

    const responseText = result.response.text();
    const jsonParsed = JSON.parse(responseText);
    res.status(200).json(jsonParsed);

  } catch (error) {
    console.error('Error recommending duration:', error);
    res.status(500).json({ error: 'Server-side estimation failure.', message: error.message });
  }
});

/**
 * Endpoint 3: Personal AI Mentor Chat (Supports standard complete response payloads)
 * POST /api/mentor/chat
 */
app.post('/api/mentor/chat', async (req, res) => {
  try {
    const { goal, currentMilestoneTitle, progress, history, latestMessage } = req.body;
    
    if (!goal || !currentMilestoneTitle || progress === undefined || !latestMessage) {
      return res.status(400).json({ error: 'Missing chat metadata parameters.' });
    }

    const contextPrompt = `You are a supportive, insightful personal AI Mentor. The user is pursuing the goal: "${goal}".
They are currently focused on the milestone: "${currentMilestoneTitle}".
Their overall roadmap completion progress is ${(progress * 100).toFixed(1)}%.
Provide helpful, concise mentorship context. Guide them to succeed. Recommend exact resources and clear action steps if asked.
Keep explanations precise, highly encouraging, and strictly below 150 words.`;

    const modelObj = genAI.getGenerativeModel({
      model: "gemini-3.5-flash",
      systemInstruction: contextPrompt
    });

    const apiHistory = [];
    if (history && Array.isArray(history)) {
      history.forEach(([sender, text]) => {
        apiHistory.push({
          role: sender === "USER" ? "user" : "model",
          parts: [{ text: text }]
        });
      });
    }

    // Add current user prompt
    apiHistory.push({
      role: "user",
      parts: [{ text: latestMessage }]
    });

    const result = await modelObj.generateContent({
      contents: apiHistory,
      generationConfig: {
        temperature: 0.7
      }
    });

    const responseText = result.response.text();
    res.status(200).json({ response: responseText });

  } catch (error) {
    console.error('Error in mentor chat proxy:', error);
    res.status(500).json({ error: 'Server-side chat proxy failed.', message: error.message });
  }
});

// Start listening only if run directly, otherwise export for serverless
if (require.main === module) {
  app.listen(PORT, () => {
    console.log(`🚀 Milestone AI Gateway securely running on port ${PORT}`);
  });
}

module.exports = app;
