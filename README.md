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
2. Définir les variables d'environnement (aucun secret dans le dépôt) :

   | Variable | Obligatoire | Rôle |
   |---|---|---|
   | `DB_URL` | oui | URL JDBC, ex. `jdbc:mysql://hote:port/smartassurance` |
   | `DB_USERNAME` / `DB_PASSWORD` | oui | Identifiants MySQL |
   | `CORS_ALLOWED_ORIGINS` | non | Origines du frontend, séparées par des virgules (défaut `http://localhost:5173`) |
   | `DEMO_ADMIN_PASSWORD`, `DEMO_GESTIONNAIRE_PASSWORD`, `DEMO_CLIENT_PASSWORD` | non | Crée le compte de démonstration correspondant s'il n'existe pas |
3. Lancer l'application :
   ```bash
   ./mvnw spring-boot:run