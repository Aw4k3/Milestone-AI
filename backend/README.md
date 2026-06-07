# Milestone AI Secure Backend Gateway (Solution 1)

This is a professional, production-ready secure API Gateway designed to offload all Gemini AI API execution logic to a trusted, server-side environment.

By routing client requests through this gateway, **your sensitive Gemini API Keys are kept 100% secure** on the server, completely eliminating the risk of reverse engineering or API key extraction from decompiled APK/AAB files.

---

## 🛠️ Scalability & High Concurrency Architecture (1,000+ Concurrent Users)

To transition this architecture to support approximately **1,000+ concurrent users**, implement the following recommended server-side enhancements:

1. **Deploy to Serverless Autoscaling Containers**:
   * Deploy this Node.js app using **Google Cloud Run** or **AWS Fargate**. These services automatically scale containers from 0 to thousands under concurrent requests.
2. **Implement Redis Caching (For Common Roadmaps)**:
   * Setting up a **Redis** cache layer on your server prevents redundant, expensive Gemini LLM generations. If a user requests a roadmap for a common goal (e.g., *"Learn Kotlin in 3 Months"*), serve it directly from Redis with a TTL of 7 days, reducing Gemini costs and response times down to milliseconds.
3. **Scale API Rate Limiting**:
   * Migrate from the in-memory `express-rate-limit` to a distributed rate-limiter backed by **Redis** so rate limits remain consistent across multiple autoscaled container instances.
4. **Upstream Load Balancing**:
   * Use an **Application Load Balancer (ALB)** or **Cloud CDN** in front of your container cluster to distribute HTTP traffic and filter out malicious attacks (DDoS Protection via AWS Shield / Google Cloud Armor).

---

## 🚀 How to Run Locally

### 1. Configure the Server environment:
Create a `.env` file in this `/backend` folder:
```env
PORT=3000
GEMINI_API_KEY=your_actual_secure_gemini_api_key
```

### 2. Install dependencies:
```bash
npm install
```

### 3. Start the node server:
```bash
npm start
```
The gateway is now active on `http://localhost:3000`.

---

## ☁️ 1-Click Serverless Deployment to Google Cloud Run

Ensure you have the `gcloud` CLI tools installed, then run the following in root directory:
```bash
gcloud run deploy milestone-ai-gateway \
  --source ./backend \
  --region us-central1 \
  --allow-unauthenticated \
  --set-env-vars GEMINI_API_KEY="your_actual_secure_gemini_api_key"
```
After deployment, copy the generated **Service URL** and set it in your Android app's environment variable `BACKEND_API_URL` within `.env` or your Google AI Studio Secrets Panel!
