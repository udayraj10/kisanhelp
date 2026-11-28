# KisanHelp Backend API

KisanHelp is a web-based agricultural advisory system for Indian farmers. It helps with crop selection, fertilizer planning, and water scheduling. The backend provides secured REST endpoints that match crop requirements with soil type, planting month, and field size to generate a crop plan.

> **Note:** Recommendations are for demonstration only. Consult a local agricultural officer before applying fertilizer or irrigation plans.

Live link: https://kisanhelp.onrender.com \
Docs: https://kisanhelp.onrender.com/swagger-ui.html

The live app runs on a free tier, so the first request may be slow.

---

## Architecture Overview

The backend uses a layered architecture built on Spring Boot 3.5.11. Persistence, business logic, and API endpoints are kept in separate layers.

```
 Client (React)
       │
       ▼
 ┌───────────┐
 │ Security  │  Spring Security + JwtAuthFilter (stateless auth)
 └─────┬─────┘
       │
       ▼
 ┌───────────┐
 │ API Layer │  Spring MVC controllers, request validation
 └─────┬─────┘
       │
       ▼
 ┌───────────┐
 │  Service  │  Advisory engine, filtering, rule checks
 └─────┬─────┘
       │
       ▼
 ┌───────────┐
 │Persistence│  Spring Data JPA / Hibernate
 └─────┬─────┘
       │
       ▼
    MySQL DB
```

### Architectural Highlights
- **Stateless authentication:** JWT is used for authentication, so the server keeps no session state.
- **DTOs:** Data Transfer Objects separate database entities from the API, so entities are not exposed directly.

---

## Data Model

All agricultural reference data is stored in MySQL. The advisory engine reads from these tables and does not call external services.

| Table | Purpose |
|---|---|
| `crops` | Crop details (name, category, temperature range) |
| `seasons` | Season names (Kharif, Rabi, Zaid) |
| `crop_seasons` | Maps crops to the seasons they can be grown in |
| `soil_crop_suitability` | Maps soil types to suitable crops |
| `fertilizer_plans` | Fertilizer type, quantity per acre, and timing for each crop |
| `water_schedules` | Irrigation frequency and quantity per crop and growth stage |
| `users` | Farmer accounts and profile |

Reference data was compiled with the help of AI research tools (ChatGPT, Perplexity) that summarized publicly available agricultural guidance from sources such as [ICAR](https://icar.org.in/), [FAO](https://www.fao.org/), and [TNAU Agritech Portal](https://agritech.tnau.ac.in/). The data is used for demonstration and has not been verified by agricultural experts.

---

## Technical Implementation

### Core Advisory Engine

The engine takes a crop, soil type, field size (acres), water source, and planting month, then returns a plan for that crop.

1. **Suitability check:** Checks whether the crop suits the soil and the planting month, using `soil_crop_suitability` and `crop_seasons`.
2. **Fertilizer plan:** Returns stage-wise fertilizer type, quantity per acre, and timing in weeks from planting.
3. **Water schedule:** Returns stage-wise irrigation frequency, water per acre, and the week range for each stage.
4. **Rain-fed fallback:** If `waterSource` is `none`, it returns rain-fed crop choices suited to dryland farming.

### Security Implementation

Security is handled by Spring Security with a custom filter:

- **Authentication flow:** The user sends credentials to `/api/auth/login`. The system verifies them, with passwords checked using BCrypt, and returns a signed JWT.
- **Request lifecycle:** `JwtAuthFilter` reads the `Bearer` token from the `Authorization` header, verifies the signature, and sets the authenticated user in the `SecurityContextHolder`.

---

## Tech Stack

| Domain | Technology |
|---|---|
| **Language & Framework** | Java 17, Spring Boot 3.5.11 |
| **Security** | Spring Security, JJWT (`io.jsonwebtoken`) |
| **Data & Persistence** | Spring Data JPA, Hibernate, MySQL Connector/J |
| **Utilities & Build** | Lombok, Maven |

---

## Core API Reference

Interactive API documentation is available at `/swagger-ui.html`. The OpenAPI JSON is at `/v3/api-docs`. Both are public. Use **Authorize** in Swagger UI with a JWT to try protected endpoints.

### Authentication & User Management

#### Register User
```http
POST /api/auth/register
```
```json
{
  "userName": "RameshKumar",
  "email": "ramesh@example.com",
  "state": "Andhra Pradesh",
  "city": "Vijayawada",
  "password": "SecurePassword123!"
}
```

#### Authenticate User
```http
POST /api/auth/login
```
```json
{
  "email": "ramesh@example.com",
  "password": "SecurePassword123!"
}
```
*Returns:* `{ "token": "<jwt-token>" }`

#### Get User Profile
```http
GET /api/profile
Authorization: Bearer <jwt-token>
```

---

### Crop & Advisory Services

The advisory flow has two steps:

1. **Filter crops:** find crops that suit a soil type, season, and category.
2. **Generate advisory:** pick a crop and get its fertilizer plan and water schedule.

#### Filter Suitable Crops
```http
GET /api/crop/filter?soilType=Black&season=Kharif&category=Pulses
Authorization: Bearer <jwt-token>
```
Returns an array of matching crops with soil suitability details. Use it to choose a crop.

#### Generate Crop Advisory
```http
POST /api/recommendation
Authorization: Bearer <jwt-token>
```
Returns the full plan for one crop: suitability, best months, fertilizer plan, and water schedule. `acre` is the field size in acres.

```json
{
  "cropName": "Rice",
  "soilType": "black",
  "acre": 5.0,
  "waterSource": "borewell",
  "monthToStart": "july"
}
```

*Response:*
```json
{
  "status": "success",
  "timestamp": "2026-11-28T13:28:39.0902583",
  "data": {
    "cropName": "Rice",
    "category": "cereal",
    "soilType": "black",
    "isSuitable": true,
    "soilMsg": "Good moisture retention",
    "bestSeason": ["kharif"],
    "monthToStart": "july",
    "isMonthSuitable": true,
    "bestMonthsToStart": ["June", "July"],
    "minTempCelsius": 20.00,
    "maxTempCelsius": 35.00,
    "fertilizerDetails": [
      {
        "fertilizerName": "DAP",
        "stage": "sowing",
        "quantityPerAcre": 50,
        "unit": "kg",
        "timingWeeks": 0,
        "instructions": "Basal fertilizer during field preparation"
      },
      {
        "fertilizerName": "Urea",
        "stage": "vegetative",
        "quantityPerAcre": 40,
        "unit": "kg",
        "timingWeeks": 4,
        "instructions": "Top dressing for tillering"
      },
      {
        "fertilizerName": "Potash",
        "stage": "flowering",
        "quantityPerAcre": 20,
        "unit": "kg",
        "timingWeeks": 8,
        "instructions": "Improves grain filling"
      }
    ],
    "waterDetails": [
      {
        "stage": "germination",
        "frequencyDays": 3,
        "perAcre": 121410,
        "unit": "liters",
        "weekStart": 1,
        "weekEnd": 2,
        "notes": "Maintain shallow standing water"
      },
      {
        "stage": "growth",
        "frequencyDays": 5,
        "perAcre": 161880,
        "unit": "liters",
        "weekStart": 3,
        "weekEnd": 8,
        "notes": "Continuous moist soil"
      },
      {
        "stage": "flowering",
        "frequencyDays": 4,
        "perAcre": 182115,
        "unit": "liters",
        "weekStart": 9,
        "weekEnd": 12,
        "notes": "Critical stage irrigation"
      },
      {
        "stage": "ripening",
        "frequencyDays": 7,
        "perAcre": 80940,
        "unit": "liters",
        "weekStart": 13,
        "weekEnd": 16,
        "notes": "Reduce irrigation"
      }
    ],
    "recommendedCrops": []
  }
}
```

---

## Quickstart

### Prerequisites
- JDK 17
- A running MySQL instance with a `kisanhelp` database. Load the schema and reference data from `<your SQL script or seed file>` before starting.

### Run

```bash
# Set environment configuration
export DB_URL="jdbc:mysql://localhost:3306/kisanhelp"
export DB_USERNAME="root"
export DB_PASSWORD="yourpassword"
export JWT_SECRET="your-secret"   # use your actual variable name

# Run
./mvnw spring-boot:run
```f