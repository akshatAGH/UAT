# Mill Mitra

A comprehensive mill management system built with Spring Boot for managing flour mill operations including pricing,
expenses, and product management.

## 📋 Project Overview

Mill Mitra is an enterprise-level application designed for flour mills to manage their daily operations, including:

- **Daily wheat price management** with automatic fallback to BhaavBook prices
- **Expense tracking** for both Chakki and Non-Chakki products
- **Price chart generation** with GST calculations for branded products
- **Product management** for various flour products (Atta, Maida, Suji, etc.)

## 🛠️ Technology Stack

| Technology       | Version | Description                    |
|------------------|---------|--------------------------------|
| Java             | 17      | Programming Language           |
| Spring Boot      | 3.2.12  | Application Framework          |
| Spring Security  | -       | Authentication & Authorization |
| Spring Data JPA  | -       | Database ORM                   |
| MySQL            | 8.x     | Database                       |
| Hibernate Envers | 6.4.10  | Entity Auditing                |
| AWS SDK          | 2.20.56 | AWS Integration                |
| Lombok           | -       | Boilerplate Code Reduction     |

## 📁 Project Structure

```
src/main/java/com/upheadmanagment/millmitra/
├── annotation/          # Custom annotations
├── configuration/       # Application configurations
├── controllers/         # REST API controllers
├── dto/                 # Data Transfer Objects
├── entity/              # JPA entities
├── enums/               # Enumeration types
├── event/               # Event handling
├── exception/           # Custom exceptions
├── interceptor/         # Request interceptors
├── listener/            # Event listeners
├── repository/          # Data access layer
├── security/            # Security configurations
├── serializer/          # Custom serializers
├── service/             # Business logic layer
└── utils/               # Utility classes
```

## 🚀 Getting Started

### Prerequisites

- Java 17 or higher
- Maven 3.6+
- MySQL 8.x
- AWS credentials (for AWS integrations)

### Running the Application

**Development Mode:**

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

**Local Mode:**

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

**Production Mode:**

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=prod
```

### Using Shell Scripts

```bash
# Auto-run
./auto-run.sh

# Development
./development_run.sh

# Production
./production-run.sh
```

## ⚙️ Configuration

The application supports multiple profiles:

| Profile | Configuration File             | Description                  |
|---------|--------------------------------|------------------------------|
| local   | `application-local.properties` | Local development            |
| dev     | `application-dev.properties`   | Development environment      |
| prod    | `application-prod.properties`  | Production environment       |
| shyam   | `application-shyam.properties` | Shyam-specific configuration |

## 📚 API Documentation

Detailed API documentation is available in the `docs/` folder:

### Available Documentation

| Document                                       | Description                                                           |
|------------------------------------------------|-----------------------------------------------------------------------|
| [Daily Wheat Price](docs/DailyWheatPrice.md)   | API for managing daily wheat prices with automatic BhaavBook fallback |
| [Other Expense](docs/OtherExpense.md)          | API for managing Chakki/Non-Chakki product expenses                   |
| [Price Chart](docs/PriceChart.md)              | API for generating daily price charts with GST calculations           |
| [Routes](docs/features/Routes.md)              | API for managing routes in Broker App for goal planning               |
| [Data Fetching](docs/features/DataFetching.md) | API for fetching sales executives and products for goal planning      |

### Key Features from Documentation

#### Daily Wheat Price API (`/api/v1/mill-mitra/daily-wheat-price`)

- Get today's wheat price
- Automatic fallback to latest BhaavBook price when not manually set
- Support for mill-specific filtering

#### Other Expense API (`/api/v1/mill-mitra/other-expense`)

- Manage expenses by product type (Chakki/Non-Chakki)
- Grouped expense retrieval with totals
- Per-quintal bulk expense tracking

#### Price Chart API (`/api/v1/mill-mitra/price-chart`)

- Generate daily price charts from ExMill prices
- Automatic separation of General Products (without GST) and Branded Products (with GST)
- Mill-specific chart filtering

#### Routes API (`/api/v2/mill-mitra/features/routes`)

- CRUD operations for route management in Broker App
- Geographical coordinates with radius-based coverage
- Soft delete functionality for data retention

#### Data Fetching API (`/api/v2/mill-mitra/features/data-fetching`)

- Fetch sales executives with role-based access control
- Get products with internal brand filtering
- Support for search and pagination

## 👥 Development Team

| Developer          | Role              | Profile                                                    |
|--------------------|-------------------|------------------------------------------------------------|
| Sunit Mal          | Backend Developer | [LinkedIn](https://www.linkedin.com/in/sunit-mal/)         |
| Priyansu Chowdhury | Backend Developer | [LinkedIn](https://www.linkedin.com/in/priyansu-chowdhury) |
| Akshat Garg        | Backend Developer | [LinkedIn](https://www.linkedin.com/in/akshatgarg76/)      |

## 📄 License

Copyright © Uphead Management 2025. All rights reserved.

No part of this code may be reproduced, distributed, or transmitted in any form or by any means, including photocopying,
recording, or other electronic or mechanical methods.

---

*For more information or support, please contact the development team.*

