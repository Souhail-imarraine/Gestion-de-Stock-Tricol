# 🔧 Configuration Guide - Tricol Supplier Chain

## 📋 Prerequisites
- Docker & Docker Compose installed
- Java 17 installed
- Maven 3.6+ installed
- Git installed

---

## 🚀 Step 1: Start Infrastructure (5 minutes)

### 1.1 Start All Services
```bash
cd supplier_chain
docker compose up -d
```

### 1.2 Verify Services Status
```bash
# Check all services are running
docker compose ps

# Expected output:
# tricol-mysql      running   3306/tcp
# tricol-keycloak   running   8080/tcp
# tricol-sonarqube  running   9000/tcp
# tricol-jenkins    running   8081/tcp, 50000/tcp
# tricol-app        running   8089/tcp
```

### 1.3 Wait for Services to Initialize
```bash
# Check MySQL is ready
docker compose logs db | grep "ready for connections"

# Check Keycloak is ready
docker compose logs keycloak | grep "Started"

# Check SonarQube is ready
docker compose logs sonarqube | grep "SonarQube is operational"
```

### 1.4 Service URLs
- **Application**: http://localhost:8089
- **Keycloak**: http://localhost:8080
- **SonarQube**: http://localhost:9000
- **Jenkins**: http://localhost:8081
- **Swagger UI**: http://localhost:8089/swagger-ui.html

---

## 🔐 Step 2: Configure Keycloak (15 minutes)

### 2.1 Access Keycloak Admin Console
1. Open: http://localhost:8080
2. Click "Administration Console"
3. Login:
   - **Username**: `admin`
   - **Password**: `admin`

### 2.2 Create Realm
1. Click dropdown "master" (top left)
2. Click "Create Realm"
3. **Realm name**: `tricol`
4. Click "Create"

### 2.3 Create Client
1. Go to **Clients** → "Create client"
2. **General Settings**:
   - Client type: `OpenID Connect`
   - Client ID: `tricol-supplier-chain`
   - Click "Next"
3. **Capability config**:
   - Client authentication: `ON`
   - Authorization: `OFF`
   - Standard flow: `ON`
   - Direct access grants: `ON`
   - Click "Next"
4. **Login settings**:
   - Valid redirect URIs: `http://localhost:8089/*`
   - Web origins: `http://localhost:8089`
   - Click "Save"

### 2.4 Get Client Secret
1. Go to **Clients** → `tricol-supplier-chain`
2. Click **Credentials** tab
3. **Copy the Client Secret** (you'll need this later)

### 2.5 Create Realm Roles
1. Go to **Realm roles** → "Create role"
2. Create these roles:
   - **Role name**: `ADMIN`
   - **Role name**: `RESPONSABLE_ACHATS`
   - **Role name**: `MAGASINIER`
   - **Role name**: `CHEF_ATELIER`

### 2.6 Create Test Users
1. Go to **Users** → "Add user"
2. **User 1 - Admin**:
   - Username: `admin`
   - Email: `admin@tricol.com`
   - First name: `Admin`
   - Last name: `User`
   - Email verified: `ON`
   - Click "Create"
3. **Set Password**:
   - Go to **Credentials** tab
   - Password: `admin123`
   - Temporary: `OFF`
   - Click "Set password"
4. **Assign Role**:
   - Go to **Role mappings** tab
   - Click "Assign role"
   - Select `ADMIN`
   - Click "Assign"

5. **User 2 - Purchase Manager**:
   - Username: `purchase_manager`
   - Email: `purchase@tricol.com`
   - Assign role: `RESPONSABLE_ACHATS`
   - Password: `purchase123`

6. **User 3 - Warehouse Manager**:
   - Username: `warehouse_manager`
   - Email: `warehouse@tricol.com`
   - Assign role: `MAGASINIER`
   - Password: `warehouse123`

### 2.7 Test Keycloak Configuration
```bash
# Test token endpoint
curl -X POST http://localhost:8080/realms/tricol/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password" \
  -d "client_id=tricol-supplier-chain" \
  -d "client_secret=YOUR_CLIENT_SECRET" \
  -d "username=admin" \
  -d "password=admin123"

# Expected: JSON with access_token
```

---

## 📊 Step 3: Configure SonarQube (10 minutes)

### 3.1 Access SonarQube
1. Open: http://localhost:9000
2. Login:
   - **Username**: `admin`
   - **Password**: `admin`
3. **Change Password** (required):
   - New password: `admin123`
   - Confirm: `admin123`

### 3.2 Generate Token
1. Click **User Avatar** (top right) → "My Account"
2. Go to **Security** tab
3. **Generate Token**:
   - Name: `jenkins-token`
   - Type: `User Token`
   - Expires in: `No expiration`
   - Click "Generate"
4. **Copy the token** (save it securely)

### 3.3 Create Project
1. Click "Create project" → "Manually"
2. **Project Settings**:
   - Project display name: `Tricol Supplier Chain`
   - Project key: `tricol-supplier-chain`
   - Main branch name: `main`
   - Click "Set Up"
3. **Analysis Method**:
   - Select "With Jenkins"
   - Click "Continue"

### 3.4 Configure Quality Gate
1. Go to **Quality Gates**
2. Click "Create"
3. **Name**: `Tricol Quality Gate`
4. **Add Conditions**:
   - Coverage: `is less than 80%` → FAILED
   - Bugs: `is greater than 0` → FAILED
   - Vulnerabilities: `is greater than 0` → FAILED
   - Code Smells: `is greater than 10` → FAILED
5. **Set as Default**

### 3.5 Test SonarQube
```bash
# Run analysis locally
mvn sonar:sonar \
  -Dsonar.projectKey=tricol-supplier-chain \
  -Dsonar.host.url=http://localhost:9000 \
  -Dsonar.login=YOUR_SONARQUBE_TOKEN

# Check results at http://localhost:9000
```

---

## 🔨 Step 4: Configure Jenkins (20 minutes)

### 4.1 Access Jenkins
1. Open: http://localhost:8081
2. **Get Initial Password**:
```bash
docker exec tricol-jenkins cat /var/jenkins_home/secrets/initialAdminPassword
```
3. Paste the password and click "Continue"

### 4.2 Install Plugins
1. Select "Install suggested plugins"
2. Wait for installation to complete
3. **Install Additional Plugins**:
   - Go to **Manage Jenkins** → "Manage Plugins"
   - **Available** tab, search and install:
     - `SonarQube Scanner`
     - `Docker Pipeline`
     - `JaCoCo`
     - `Maven Integration`
     - `Pipeline: Stage View`
   - Click "Install without restart"

### 4.3 Create Admin User
1. **Create First Admin User**:
   - Username: `admin`
   - Password: `admin123`
   - Full name: `Jenkins Admin`
   - Email: `admin@tricol.com`
   - Click "Save and Continue"

### 4.4 Configure Global Tools
1. Go to **Manage Jenkins** → "Global Tool Configuration"
2. **Maven**:
   - Click "Add Maven"
   - Name: `Maven-3.9`
   - Install automatically: `ON`
   - Version: `3.9.6`
3. **JDK**:
   - Click "Add JDK"
   - Name: `JDK-17`
   - Install automatically: `ON`
   - Version: `Eclipse Temurin 17`
4. **SonarQube Scanner**:
   - Click "Add SonarQube Scanner"
   - Name: `SonarQube Scanner`
   - Install automatically: `ON`
5. Click "Save"

### 4.5 Configure SonarQube Integration
1. Go to **Manage Jenkins** → "Configure System"
2. **SonarQube servers**:
   - Click "Add SonarQube"
   - Name: `SonarQube`
   - Server URL: `http://sonarqube:9000`
   - Server authentication token: Click "Add" → "Jenkins"
     - Kind: `Secret text`
     - Secret: `YOUR_SONARQUBE_TOKEN`
     - ID: `sonarqube-token`
     - Description: `SonarQube Token`
     - Click "Add"
   - Select the token from dropdown
3. Click "Save"

### 4.6 Create Pipeline Job
1. Click "New Item"
2. **Item name**: `tricol-supplier-chain-pipeline`
3. Select "Pipeline"
4. Click "OK"
5. **Pipeline Configuration**:
   - Definition: `Pipeline script`
   - **Script**: Copy the Jenkinsfile content:

```groovy
pipeline {
    agent any
    
    tools {
        maven 'Maven-3.9'
        jdk 'JDK-17'
    }
    
    environment {
        SONAR_HOST_URL = 'http://sonarqube:9000'
        SONAR_TOKEN = credentials('sonarqube-token')
    }
    
    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }
        
        stage('Build') {
            steps {
                sh 'mvn clean compile'
            }
        }
        
        stage('Unit Tests') {
            steps {
                sh 'mvn test'
            }
            post {
                always {
                    junit '**/target/surefire-reports/*.xml'
                    jacoco(
                        execPattern: '**/target/jacoco.exec',
                        classPattern: '**/target/classes',
                        sourcePattern: '**/src/main/java'
                    )
                }
            }
        }
        
        stage('SonarQube Analysis') {
            steps {
                withSonarQubeEnv('SonarQube') {
                    sh '''
                        mvn sonar:sonar \
                        -Dsonar.projectKey=tricol-supplier-chain \
                        -Dsonar.host.url=${SONAR_HOST_URL} \
                        -Dsonar.login=${SONAR_TOKEN}
                    '''
                }
            }
        }
        
        stage('Quality Gate') {
            steps {
                timeout(time: 5, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }
        
        stage('Package') {
            steps {
                sh 'mvn package -DskipTests'
            }
        }
    }
    
    post {
        success {
            echo 'Pipeline completed successfully!'
        }
        failure {
            echo 'Pipeline failed!'
        }
        always {
            cleanWs()
        }
    }
}
```

6. Click "Save"

---

## 🧪 Step 5: Run Tests (5 minutes)

### 5.1 Update Application Configuration
1. **Update Client Secret** in `application.properties`:
```properties
# Replace with your Keycloak client secret
keycloak.credentials.secret=YOUR_CLIENT_SECRET_FROM_KEYCLOAK
```

2. **Restart Application**:
```bash
docker compose restart app
```

### 5.2 Run Unit Tests
```bash
# Run all tests
mvn clean test

# Expected output:
# Tests run: X, Failures: 0, Errors: 0, Skipped: 0
```

### 5.3 Generate Coverage Report
```bash
# Generate JaCoCo report
mvn jacoco:report

# View report
open target/site/jacoco/index.html
# Or on Windows: start target/site/jacoco/index.html
```

### 5.4 Test Authentication Modes

**Test JWT Mode (Default)**:
```bash
# Login with JWT
curl -X POST http://localhost:8089/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}'

# Expected: JSON with accessToken
```

**Test OAuth2 Mode**:
```bash
# Switch to OAuth2 mode
export OAUTH2_ENABLED=true
docker compose restart app

# Get token from Keycloak
curl -X POST http://localhost:8080/realms/tricol/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password" \
  -d "client_id=tricol-supplier-chain" \
  -d "client_secret=YOUR_CLIENT_SECRET" \
  -d "username=admin" \
  -d "password=admin123"
```

---

## 🚀 Step 6: Run Jenkins Pipeline (10 minutes)

### 6.1 Trigger Pipeline
1. Go to Jenkins: http://localhost:8081
2. Click on `tricol-supplier-chain-pipeline`
3. Click "Build Now"

### 6.2 Monitor Pipeline Execution
1. Click on the build number (e.g., "#1")
2. Click "Console Output" to view logs
3. **Expected Stages**:
   - ✅ Checkout
   - ✅ Build
   - ✅ Unit Tests
   - ✅ SonarQube Analysis
   - ✅ Quality Gate
   - ✅ Package

### 6.3 View Results
1. **JaCoCo Coverage Report**:
   - In build page → "Coverage Report"
   - Should show ≥ 80% coverage

2. **SonarQube Analysis**:
   - Go to http://localhost:9000
   - Click on "tricol-supplier-chain" project
   - Check quality gate status

### 6.4 Pipeline Success Indicators
- ✅ All stages green
- ✅ Tests passed
- ✅ Coverage ≥ 80%
- ✅ SonarQube quality gate passed
- ✅ No build errors

---

## ✅ Verification Checklist

### Infrastructure
- [ ] All Docker containers running
- [ ] MySQL accessible on port 3306
- [ ] Application accessible on port 8089
- [ ] Swagger UI accessible: http://localhost:8089/swagger-ui.html

### Keycloak
- [ ] Realm "tricol" created
- [ ] Client "tricol-supplier-chain" configured
- [ ] Roles created (ADMIN, RESPONSABLE_ACHATS, etc.)
- [ ] Test users created with passwords
- [ ] Token endpoint working

### SonarQube
- [ ] Admin password changed
- [ ] Token generated
- [ ] Project "tricol-supplier-chain" created
- [ ] Quality gate configured
- [ ] Analysis runs successfully

### Jenkins
- [ ] Admin user created
- [ ] Required plugins installed
- [ ] Global tools configured (Maven, JDK, SonarQube Scanner)
- [ ] SonarQube integration configured
- [ ] Pipeline job created
- [ ] Pipeline runs successfully

### Tests
- [ ] Unit tests pass: `mvn test`
- [ ] Coverage ≥ 80%
- [ ] JWT authentication works
- [ ] OAuth2 authentication works
- [ ] Permission-based authorization works

---

## 🆘 Troubleshooting

### Services Not Starting
```bash
# Check logs
docker compose logs [service-name]

# Restart specific service
docker compose restart [service-name]

# Recreate all services
docker compose down -v
docker compose up -d
```

### Keycloak Issues
- **Can't access admin console**: Wait 2-3 minutes for startup
- **Realm not found**: Check realm name is exactly "tricol"
- **Token request fails**: Verify client secret matches

### SonarQube Issues
- **Can't login**: Default is admin/admin, then change password
- **Analysis fails**: Check token is valid and project key matches
- **Quality gate fails**: Review coverage and code quality metrics

### Jenkins Issues
- **Plugins not installing**: Check internet connection
- **Pipeline fails**: Check Maven and JDK are configured
- **SonarQube integration fails**: Verify token and URL are correct

### Application Issues
- **App won't start**: Check database connection
- **Authentication fails**: Verify JWT secret or Keycloak configuration
- **Tests fail**: Check test database configuration

---

## 📞 Support Commands

```bash
# View all service logs
docker compose logs -f

# Check service health
docker compose ps

# Restart application only
docker compose restart app

# Clean restart everything
docker compose down -v && docker compose up -d

# Check application logs
docker compose logs -f app

# Access MySQL directly
docker exec -it tricol-mysql mysql -u root -p

# Check Jenkins initial password
docker exec tricol-jenkins cat /var/jenkins_home/secrets/initialAdminPassword
```

---

## 🎉 Success!

If all steps completed successfully, you now have:
- ✅ Complete infrastructure running in Docker
- ✅ Keycloak OAuth2 server configured
- ✅ SonarQube code quality analysis
- ✅ Jenkins CI/CD pipeline
- ✅ Dual authentication (JWT + OAuth2)
- ✅ 80%+ test coverage
- ✅ Production-ready application

**Your Tricol Supplier Chain application is ready for production! 🚀**