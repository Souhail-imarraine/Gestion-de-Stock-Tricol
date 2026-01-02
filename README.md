# Tricol Supplier Chain - Security Implementation

## 🔐 Security Features Implemented

✅ JWT Authentication & Authorization
✅ Role-Based Access Control (RBAC)
✅ Dynamic Permission Management
✅ Refresh Token Support
✅ Audit Logging
✅ Password Encryption (BCrypt)
✅ Method-Level Security (@PreAuthorize)

## 🚀 Quick Start

### Prerequisites
- Java 17
- Maven 3.6+
- MySQL 8.0
- Docker (optional)

### Run Locally

```bash
# 1. Clone the repository
git clone <your-repo-url>
cd supplier_chain

# 2. Configure database in application.properties
# Update: spring.datasource.url, username, password

# 3. Run the application
./mvnw spring-boot:run
```

### Run with Docker

```bash
# Build and run with docker-compose
docker-compose up --build

# Access the application
http://localhost:8080
```

## 📋 API Endpoints

### Authentication
- `POST /api/v1/auth/register` - Register new user
- `POST /api/v1/auth/login` - Login
- `POST /api/v1/auth/refresh-token` - Refresh access token
- `POST /api/v1/auth/logout` - Logout

### Swagger Documentation
- `http://localhost:8080/swagger-ui.html`

## 👥 Default Roles

| Role | Description |
|------|-------------|
| ADMIN | Full system access |
| RESPONSABLE_ACHATS | Purchase manager |
| MAGASINIER | Warehouse manager |
| CHEF_ATELIER | Workshop supervisor |

## 🔑 Permissions Matrix

See the security guide document for complete permission mappings.

## 🧪 Testing

```bash
# Run all tests
./mvnw test

# Run specific test
./mvnw test -Dtest=AuthServiceTest
```

## 📦 Deployment

### GitHub Actions
The project includes CI/CD pipeline. Configure these secrets in GitHub:
- `DOCKER_USERNAME` - Docker Hub username
- `DOCKER_PASSWORD` - Docker Hub token
- `JWT_SECRET` - Production JWT secret key

### Environment Variables
```properties
SPRING_DATASOURCE_URL=jdbc:mysql://localhost:3306/team_tricol_supplier_chain
SPRING_DATASOURCE_USERNAME=root
SPRING_DATASOURCE_PASSWORD=your_password
JWT_SECRET=your_secret_key_minimum_256_bits
JWT_EXPIRATION=86400000
JWT_REFRESH_EXPIRATION=604800000
```

## 📝 License
This project is for educational purposes.
