# 🎯 Step-by-Step Implementation Tasks

## ✅ **COMPLETED STEPS**

### **Phase 1: Security Configuration**
- ✅ OAuth2SecurityConfig.java - Keycloak integration
- ✅ SecurityConfig.java - JWT authentication (conditional)
- ✅ Dual authentication mode support

### **Phase 2: Infrastructure**
- ✅ docker-compose.yml - Complete infrastructure
  - MySQL database
  - Keycloak OAuth2 server
  - SonarQube code quality
  - Jenkins CI/CD
  - Spring Boot application
- ✅ Dockerfile - Application containerization

### **Phase 3: CI/CD Pipeline**
- ✅ Jenkinsfile - Complete pipeline
- ✅ pom.xml - JaCoCo (80% coverage) + SonarQube plugin
- ✅ sonar-project.properties - SonarQube configuration

### **Phase 4: Testing**
- ✅ OAuth2AuthenticationTest.java - Tests 1-2
- ✅ ResourceAuthorizationTest.java - Tests 3-9

---

## 🔄 **NEXT STEPS - Manual Configuration**

### **Step 1: Start Infrastructure** ⏱️ 5 minutes

```bash
cd supplier_chain
docker-compose up -d
```

Wait for all services to start:
```bash
docker-compose ps
```

---

### **Step 2: Configure Keycloak** ⏱️ 10 minutes

1. Open http://localhost:8080
2. Login: admin/admin
3. Create Realm:
   - Click "Create Realm"
   - Name: `tricol`
   - Click "Create"

4. Create Client:
   - Clients → Create Client
   - Client ID: `tricol-supplier-chain`
   - Client Protocol: `openid-connect`
   - Next → Save
   - Settings:
     - Access Type: `confidential`
     - Valid Redirect URIs: `http://localhost:8089/*`
     - Save
   - Credentials tab → Copy Client Secret

5. Create Roles:
   - Realm Roles → Create Role
   - Add: ADMIN, RESPONSABLE_ACHATS, MAGASINIER, CHEF_ATELIER

6. Create Test User:
   - Users → Add User
   - Username: `testuser`
   - Email: `test@tricol.com`
   - Save
   - Credentials tab → Set password
   - Role Mappings → Assign roles

---

### **Step 3: Configure SonarQube** ⏱️ 5 minutes

1. Open http://localhost:9000
2. Login: admin/admin (change password)
3. Generate Token:
   - My Account → Security → Generate Token
   - Name: `jenkins-token`
   - Copy token
4. Create Project:
   - Projects → Create Project
   - Key: `tricol-supplier-chain`

---

### **Step 4: Configure Jenkins** ⏱️ 15 minutes

1. Open http://localhost:8081
2. Get initial password:
```bash
docker exec tricol-jenkins cat /var/jenkins_home/secrets/initialAdminPassword
```

3. Install suggested plugins + additional:
   - SonarQube Scanner
   - Docker Pipeline
   - JaCoCo
   - Maven Integration

4. Configure Tools:
   - Manage Jenkins → Global Tool Configuration
   - Maven: Name `Maven-3.9`, Install automatically
   - JDK: Name `JDK-17`, Install automatically

5. Configure SonarQube:
   - Manage Jenkins → Configure System
   - SonarQube servers → Add
   - Name: `SonarQube`
   - URL: `http://sonarqube:9000`
   - Add credential (Secret text) with SonarQube token

6. Create Pipeline:
   - New Item → Pipeline
   - Name: `tricol-supplier-chain-pipeline`
   - Pipeline script from SCM or paste Jenkinsfile content

---

### **Step 5: Update Application Configuration** ⏱️ 5 minutes

Update `application.properties` with Keycloak client secret:

```properties
# Copy from Keycloak Credentials tab
keycloak.credentials.secret=YOUR_CLIENT_SECRET_HERE
```

Restart application:
```bash
docker-compose restart app
```

---

### **Step 6: Run Tests** ⏱️ 5 minutes

```bash
# Run all tests
mvn clean test

# Generate coverage report
mvn jacoco:report

# View report
open target/site/jacoco/index.html
```

---

### **Step 7: Run SonarQube Analysis** ⏱️ 5 minutes

```bash
mvn sonar:sonar \
  -Dsonar.projectKey=tricol-supplier-chain \
  -Dsonar.host.url=http://localhost:9000 \
  -Dsonar.login=YOUR_SONARQUBE_TOKEN
```

Check results at http://localhost:9000

---

### **Step 8: Test Authentication Modes** ⏱️ 10 minutes

**Test JWT Mode (Local):**
```bash
# Set JWT mode
export OAUTH2_ENABLED=false
docker-compose restart app

# Test login
curl -X POST http://localhost:8089/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}'
```

**Test OAuth2 Mode (Keycloak):**
```bash
# Set OAuth2 mode
export OAUTH2_ENABLED=true
docker-compose restart app

# Get token from Keycloak
curl -X POST http://localhost:8080/realms/tricol/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password" \
  -d "client_id=tricol-supplier-chain" \
  -d "client_secret=YOUR_CLIENT_SECRET" \
  -d "username=testuser" \
  -d "password=password"
```

---

### **Step 9: Run Jenkins Pipeline** ⏱️ 10 minutes

1. Open Jenkins pipeline
2. Click "Build Now"
3. Monitor stages:
   - ✅ Checkout
   - ✅ Build
   - ✅ Unit Tests
   - ✅ SonarQube Analysis
   - ✅ Quality Gate
   - ✅ Package
   - ✅ Build Docker Image
   - ✅ Deploy

---

### **Step 10: Verify Everything** ⏱️ 5 minutes

**Checklist:**
- [ ] Application running: http://localhost:8089/swagger-ui.html
- [ ] Keycloak configured: http://localhost:8080
- [ ] SonarQube analysis passed: http://localhost:9000
- [ ] Jenkins pipeline successful: http://localhost:8081
- [ ] Tests passing: `mvn test`
- [ ] Coverage ≥ 80%: Check JaCoCo report
- [ ] JWT authentication works
- [ ] OAuth2 authentication works
- [ ] Permissions enforced correctly

---

## 📊 **Expected Results**

### **Test Coverage**
- Minimum: 80%
- Target: 85%+

### **SonarQube Quality Gate**
- Bugs: 0
- Vulnerabilities: 0
- Code Smells: < 10
- Coverage: ≥ 80%
- Duplications: < 3%

### **Jenkins Pipeline**
- All stages pass
- Build time: < 10 minutes
- Docker image created
- Application deployed

---

## 🎉 **Success Criteria**

✅ All services running in Docker  
✅ Keycloak configured with realm and client  
✅ SonarQube quality gate passes  
✅ Jenkins pipeline executes successfully  
✅ Test coverage ≥ 80%  
✅ JWT authentication works  
✅ OAuth2 authentication works  
✅ Permission-based authorization enforced  
✅ Audit logs created  
✅ API documentation accessible  

---

## 🆘 **Troubleshooting**

### **Services not starting**
```bash
docker-compose down -v
docker-compose up -d
docker-compose logs -f
```

### **Keycloak connection issues**
- Check issuer-uri in application.properties
- Verify client secret matches
- Ensure realm name is correct

### **SonarQube analysis fails**
- Verify token is valid
- Check SonarQube is running
- Ensure project key matches

### **Tests failing**
- Check database is running
- Verify test profile configuration
- Review test logs

---

## 📞 **Support**

For issues, check:
1. Docker logs: `docker-compose logs [service]`
2. Application logs: `docker-compose logs app`
3. Test output: `mvn test`
4. SonarQube dashboard
5. Jenkins console output

---

**Total Setup Time: ~60 minutes**

**Ready to deploy! 🚀**
