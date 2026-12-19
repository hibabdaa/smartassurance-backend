## Architecture en couches (OBLIGATOIRE)
- api/controller : endpoints REST uniquement, aucune logique métier
- dto : tous les objets requête/réponse, @Valid sur chaque Request DTO
- entity : entités JPA, enums dans entity/enums/
- repository : interfaces Spring Data JPA
- service : logique métier, transactions, calculs

## Invariants durs
- AUCUN secret en dur
- Chaque nouvelle méthode de service DOIT avoir un test dans src/test/java/.../service/
- Mapping DTO ↔ entité dans le service, pas dans le controller
- Injection par constructeur (pas @Autowired sur champ)

## Vérification avant commit
- .\mvnw.cmd test — TOUS les tests doivent passer
- NE PAS ajouter JaCoCo ou config de couverture sans demande explicite