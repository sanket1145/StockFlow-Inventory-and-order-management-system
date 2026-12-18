# StockFlow – Inventory and Order Management System

A full-stack inventory and order management application built using Java Spring Boot, React, PostgreSQL and Docker. StockFlow helps businesses manage products, categories, customers, stock movements and customer orders through a centralized dashboard.

## Features

- **Authentication:** JWT-based login and role-based access control.
- **Dashboard:** Overview of products, customers, orders and low-stock products.
- **Product Management:** Create, view, update, search and deactivate products.
- **Category Management:** Organize products into categories.
- **Inventory Management:** Track stock IN, OUT and ADJUSTMENT movements.
- **Customer Management:** Maintain customer details and order history.
- **Order Management:** Create orders, calculate totals, check stock availability and cancel eligible orders.
- **Business Rules:** Prevent negative inventory and restore stock when eligible orders are cancelled.
- **Responsive UI:** Desktop and mobile-friendly interface.
- **Docker Support:** Run the application and database using Docker Compose.

## Technology Stack

| Layer | Technologies |
|---|---|
| Backend | Java 21, Spring Boot, Spring Security |
| ORM | Spring Data JPA, Hibernate |
| Frontend | React, JavaScript, Vite |
| Styling | Tailwind CSS |
| Database | PostgreSQL |
| Authentication | JWT, BCrypt |
| API Testing | Postman |
| Containerization | Docker, Docker Compose |
| Build Tools | Maven, npm |

## User Roles

**ADMIN**
- Manage products and categories.
- Perform inventory adjustments.
- Manage customers and orders.
- Access administrative operations.

**STAFF**
- View products, categories and inventory.
- Manage customers.
- Create and manage eligible customer orders.

## Project Architecture

```text
StockFlow/
├── backend/
│   └── Spring Boot REST API
├── frontend/
│   └── React application
├── database/
│   ├── Dockerfile
│   └── init/
│       └── 01-schema.sql
├── docker-compose.yml
└── README.md
```

## Run Locally Using Docker

### Prerequisites
- Docker Desktop
- Git

### 1. Clone the repository

```bash
git clone https://github.com/sanket1145/StockFlow-Inventory-and-order-management-system.git
cd StockFlow-Inventory-and-order-management-system
```

### 2. Configure environment variables

Create a `.env` file in the project root:

```env
DB_USERNAME=postgres
DB_PASSWORD=your_secure_database_password
JWT_SECRET=your_base64_encoded_32_byte_secret
```

Keep this file private. Never commit it to GitHub.

### 3. Start the application

```bash
docker compose up -d --build
```

### 4. Access the application

- Frontend: http://localhost
- Backend health check: http://localhost/api/v1/health

### 5. Stop the application

```bash
docker compose down
```

To preserve database records, do not use `docker compose down -v`.

## API Overview

All backend endpoints use the `/api/v1` prefix.

| Module | Functionality |
|---|---|
| Authentication | Register and login |
| Products | Product CRUD and search |
| Categories | Category management |
| Inventory | Stock levels and stock movements |
| Customers | Customer management |
| Orders | Order creation, details and cancellation |
| Health | Backend health check |

## Security

- JWT authentication.
- BCrypt password hashing.
- Role-based authorization.
- Environment-based database credentials and JWT secret.
- Protected API endpoints.
- Database backups and environment secrets excluded from version control.

## Future Improvements

- Cloud deployment.
- Automated CI/CD pipeline.
- API documentation with Swagger/OpenAPI.
- Pagination and advanced reporting.
- Automated integration testing.

## Author

**Sanket Patil**

Computer Engineering | Java Backend & Full-Stack Development

GitHub: [sanket1145](https://github.com/sanket1145)

---

*StockFlow is a portfolio project developed to demonstrate full-stack application development, REST API design, database management, authentication, authorization and Docker-based deployment.*