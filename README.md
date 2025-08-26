# 🤖 AI Scrum Master MVP

An AI-powered Scrum Master that automates agile workflows, detects blockers, and provides context-aware insights.

## 🚀 Quick Start

1. **Setup Environment**
   ```bash
   cp .env.example .env
   # Add your OpenAI and Pinecone API keys to .env
   ```

2. **Run with Docker**
   ```bash
   ./scripts/setup.sh
   ```

3. **Access Application**
   - Frontend: http://localhost:3000
   - Backend API: http://localhost:8080/api

## 🧠 AI Features

### 1. **Blocker Detection**
- Analyzes daily standup entries using GPT-4
- Identifies risk patterns and team sentiment issues
- Provides actionable recommendations

### 2. **Context-Aware Q&A**
- RAG-powered responses using Pinecone vector store
- Ask questions like: "What blockers are affecting our sprint?"
- Sources data from sprints, stories, and team updates

### 3. **Smart Insights**
- Team health monitoring with mood/confidence tracking
- Velocity trend analysis
- Proactive risk identification

## 🛠 Tech Stack

**AI & LLM:**
- OpenAI GPT-4 for natural language processing
- Pinecone vector database for RAG
- Spring AI for LLM integration

**Backend:**
- Spring Boot 3.2 with Java 17
- PostgreSQL for data persistence
- Docker containerization

**Frontend:**
- React 18 with TypeScript
- Material-UI for professional design
- Recharts for burndown visualization

## 📊 Key Endpoints

```bash
# AI Blocker Detection
POST /api/ai/analyze-blockers

# Context-Aware Q&A
POST /api/ai/ask
{
  "question": "What are our main blockers?",
  "contextType": "CURRENT_SPRINT"
}

# Sprint Insights
GET /api/ai/sprint-insights/{sprintId}
```

## 🔧 MVP Limitations

This is an MVP focused on core AI features:
- Mock data for demonstration
- Basic authentication
- Single-tenant setup
- Limited UI features

## 🚀 Next Steps

1. **Phase 2**: Local LLaMA integration, Redis caching
2. **Phase 3**: Kubernetes deployment, MLOps with MLflow
3. **Phase 4**: Advanced analytics, Prometheus monitoring

## 💡 Example Queries

- "What blockers are affecting our current sprint?"
- "How is team sentiment trending this week?"
- "Which stories are at risk of not completing?"
- "What were the key outcomes from our last retrospective?"

---

Built with ❤️ for agile teams. The AI understands your sprints so you can focus on delivery.