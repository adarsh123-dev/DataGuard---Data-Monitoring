# 🛡️ DataGuard – Data Quality Monitoring & Cleaning Platform

DataGuard is a full-stack web application designed to monitor, analyze, and improve data quality. It helps users connect different data sources, identify data inconsistencies, perform data cleaning, and receive email notifications with cleaned data files.

The platform provides a centralized dashboard to manage data sources, monitor quality scans, review detected issues, and track cleaning activities.

## 🚀 Key Features

- **User Authentication & Authorization** – Secure registration and login using Spring Security and JWT authentication.
- **Data Source Management** – Add, test, manage, and delete data sources.
- **Multiple Data Source Types** – Support for CSV, Excel, MySQL, and REST API connections.
- **Data Quality Scanning** – Identify data quality problems and inconsistencies.
- **Issue Detection** – Detect missing values, duplicate records, invalid emails, unnecessary spaces, and invalid numeric or date values.
- **Automated Data Cleaning** – Clean supported datasets and separate problematic records.
- **Data Cleaning Reports** – Track total records, cleaned records, quarantined records, and failed records.
- **Email Notifications** – Receive cleaning completion emails with cleaned data files as attachments.
- **Audit Logging** – Maintain records of important user activities.
- **Dashboard Analytics** – View data sources, scans, records, valid records, invalid records, and detected issues.
- **Centralized Exception Handling** – Consistent API error responses with appropriate HTTP status codes.

## 🛠️ Technology Stack

### Backend
- Java 21
- Spring Boot 4
- Spring Security
- Spring Data JPA
- Hibernate
- JWT Authentication
- Maven
- RESTful APIs
- Apache POI
- Apache Commons CSV

### Frontend
- React.js
- JavaScript
- Vite
- Axios
- React Router
- Recharts
- Lucide React
- CSS

### Database & Deployment
- MySQL
- TiDB Cloud
- Render (Backend Deployment)
- Vercel (Frontend Deployment)
- Brevo API (Email Notifications)

## 🏗️ Project Architecture

```text
              ┌──────────────────────┐
              │    React Frontend    │
              │     (Vercel)         │
              └──────────┬───────────┘
                         │
                    REST API
                         │
              ┌──────────▼───────────┐
              │   Spring Boot API   │
              │      (Render)       │
              └──────────┬───────────┘
                         │
          ┌──────────────┼──────────────┐
          │              │              │
     ┌────▼─────┐  ┌─────▼──────┐ ┌────▼─────┐
     │  MySQL   │  │ Data Quality│ │  Brevo   │
     │  / TiDB  │  │  & Cleaning │ │   Email  │
     └──────────┘  └────────────┘ └──────────┘
```

## 📊 Data Quality Checks

DataGuard helps identify common data quality issues, including:

| Issue | Description |
|---|---|
| Missing Values | Detects empty or null values |
| Duplicate Records | Identifies repeated records |
| Invalid Emails | Detects incorrectly formatted email addresses |
| Extra Spaces | Identifies unnecessary leading and trailing spaces |
| Invalid Numbers | Detects invalid numeric values |
| Invalid Dates | Identifies incorrectly formatted date values |

## 📧 Email Notifications

DataGuard integrates with the Brevo API to send automated email notifications.

When a cleaning job completes, users receive:
- Cleaning completion notification.
- Number of cleaned records.
- Number of quarantined records.
- Generated cleaned-data file as an email attachment.

## 🔐 Security

- JWT-based authentication.
- Password hashing using BCrypt.
- Spring Security authorization.
- Encrypted database credentials.
- Environment-based configuration for sensitive information.
- Centralized exception handling.

## ⚙️ Backend Setup

### Prerequisites

- Java 21 or higher
- Maven
- MySQL or compatible database
- Git

### 1. Clone the repository

```bash
git clone YOUR_BACKEND_REPOSITORY_URL
cd dataguard
```

### 2. Configure environment variables

Configure the following environment variables before starting the backend:

```properties
SPRING_DATASOURCE_URL=your_database_url
SPRING_DATASOURCE_USERNAME=your_database_username
SPRING_DATASOURCE_PASSWORD=your_database_password

JWT_SECRET=your_jwt_secret

DATASOURCE_ENCRYPTION_KEY=your_encryption_key

BREVO_API_KEY=your_brevo_api_key
APP_MAIL_FROM=your_verified_sender_email
```

**Important:** Never commit actual passwords, API keys, JWT secrets, or encryption keys to GitHub.

### 3. Run the application

```bash
mvn spring-boot:run
```

Backend runs at:

```text
http://localhost:8085
```

## 💻 Frontend Setup

### Prerequisites

- Node.js
- npm

### 1. Clone the repository

```bash
git clone YOUR_FRONTEND_REPOSITORY_URL
cd dataguard-frontend
```

### 2. Install dependencies

```bash
npm install
```

### 3. Configure the API URL

Update the frontend API configuration to point to your backend:

```javascript
baseURL: "YOUR_BACKEND_API_URL"
```

### 4. Start the frontend

```bash
npm run dev
```

## 🌐 Live Demo

- **Frontend:** https://data-guard-data-monitoring-frontend.vercel.app/
- **Backend:** https://dataguard-data-monitoring.onrender.com

## 📸 Application Modules

- Dashboard
- Data Sources
- Quality Scans
- Data Cleaning
- Audit Logs
- Email Notifications

## 🎯 Project Objective

The main objective of DataGuard is to simplify data quality management by providing a centralized platform for identifying data inconsistencies, monitoring data quality, and automating data cleaning workflows.

It aims to reduce manual data-cleaning efforts, improve data reliability, and help users maintain better-quality datasets.

## 👨‍💻 Developer

**Adarsh Kumar**

- GitHub: https://github.com/adarsh123-dev

## 📄 License

This project is developed for educational and portfolio purposes.
