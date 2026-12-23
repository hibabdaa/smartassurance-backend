# SmartAssurance - Backend

API REST de gestion des demandes de remboursement avec détection de fraude (moteur de règles + agent IA).

## 🛠️ Technologies
- Java 17 / Spring Boot 4.2.0
- Spring Security (authentification)
- Spring Data JPA / Hibernate
- MySQL (base de données hébergée sur Railway)
- Spring AI (Ollama / Llama 3.1)
- Maven

// a)

## 🚀 Lancement local
1. Cloner le dépôt
2. Configurer la base de données dans `src/main/resources/application.properties`
3. Lancer l'application :
   ```bash
   ./mvnw spring-boot:run