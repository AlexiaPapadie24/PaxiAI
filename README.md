# PaxiAI - alpha

Web application that analyses ceasefire agreements (PDF): obligations, exceptions, verification mechanisms,
unclear or missing parts, clarity score, accusation check, monitoring of obligations (real dates and status) and an airspace section (rules about aircraft and drones).

Stack: Spring Boot, Spring Data JPA + PostgreSQL, Apache PDFBox, LLM API in OpenAI format (Gemini free plan by default), ChromaDB (RAG), Thymeleaf.

## Run
1. `docker compose up -d`            (starts PostgreSQL and ChromaDB)
2. Set the key (optional, without it the app runs in DEMO mode with sample data):
   - Free key: https://aistudio.google.com/apikey (Gemini, no card needed)
   - PowerShell: `$env:LLM_API_KEY="your-key"`
   - Other provider (e.g. OpenAI): also set `LLM_BASE_URL`, `LLM_MODEL`, `LLM_EMBEDDING_MODEL` (see application.properties)
3. `mvn spring-boot:run`
4. Open http://localhost:8081

## Structure
- `controller/` web pages  - `service/` PDF, LLM, ChromaDB, analysis logic  - `repository/` database access
- `model/` entities and result records  - `util/` text cleaning and clause splitting
- `resources/templates/` Thymeleaf pages  - `resources/static/css/` styles
