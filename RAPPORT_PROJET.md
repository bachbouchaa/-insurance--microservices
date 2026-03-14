# Rapport de Projet

## 1. Informations generales

- Titre: End-to-End Insurance Claim Processing
- Type: Projet de cours
- Objectif: Concevoir un systeme de traitement de sinistres assurance de bout en bout, avec plusieurs styles d API et un workflow metier complet.
- Approche: Architecture microservices simplifiee avec orchestration centrale.

## 2. Objectifs fonctionnels

Le projet couvre le cycle complet d un dossier de sinistre:

1. Soumission de la demande
2. Verification d identite
3. Validation de police
4. Detection de fraude
5. Evaluation des regles metier
6. Revue documentaire
7. Evaluation expert
8. Calcul de compensation
9. Autorisation de paiement
10. Notification client
11. Suivi et historique du dossier

Etats terminaux possibles:

- COMPLETED
- REJECTED
- SUSPENDED

## 3. Architecture retenue

Le systeme est organise autour de 6 modules:

1. shared-models
- Role: Enums, DTO, modeles partages.
- Nature: Bibliotheque interne.

2. claim-submission-service
- Role: Point d entree client pour soumettre un sinistre.
- Protocole: REST.
- Port: 8081.
- Nature: Externe (client-facing).

3. policy-validation-service
- Role: Verification validite/couverture de police.
- Protocole: SOAP.
- Port: 8084.
- Nature: Service partenaire simule.

4. fraud-detection-service
- Role: Evaluation du risque fraude.
- Protocole: gRPC.
- Port: gRPC 9091.
- Nature: Service partenaire simule.

5. claim-tracking-service
- Role: Consultation statut et historique.
- Protocole: GraphQL.
- Port: 8082.
- Nature: Externe (client-facing).

6. workflow-orchestrator
- Role: Coeur metier et orchestration du workflow.
- Protocole: Interne (REST inter-service) + appels SOAP/gRPC vers partenaires.
- Port: 8080.
- Nature: Interne central.

## 4. Interactions entre composants

Flux principaux:

1. Client -> claim-submission-service (REST)
- Soumettre un sinistre.

2. claim-submission-service -> workflow-orchestrator (REST interne)
- Declencher le traitement de bout en bout.

3. workflow-orchestrator -> policy-validation-service (SOAP)
- Verifier validite et couverture de police.

4. workflow-orchestrator -> fraud-detection-service (gRPC)
- Obtenir niveau de risque fraude.

5. Client -> claim-tracking-service (GraphQL)
- Lire statut courant et historique du dossier.

6. claim-tracking-service -> workflow-orchestrator (REST interne)
- Recuperer les donnees de reference de suivi.

## 5. Logique metier centrale

Le module workflow-orchestrator execute les decisions metier de facon centralisee:

- Verification identite (interne)
- Regles d eligibilite (interne)
- Revue documentaire (interne)
- Evaluation expert (interne)
- Calcul compensation (interne)
- Autorisation paiement (interne)
- Notifications (interne)
- Mise a jour statut/historique (interne)

Services externes appeles:

- SOAP policy-validation-service
- gRPC fraud-detection-service

## 6. Regles metier implementees

Regles critiques:

1. Identite invalide -> REJECTED
2. Police invalide ou non couverte -> POLICY_REJECTED
3. Risque HIGH et montant > 5000 -> AUTO_REJECTED
4. Documents manquants -> SUSPENDED
5. Documents invalides -> DOCUMENTS_REJECTED
6. Rejet expert -> REJECTED
7. Paiement refuse -> REJECTED (avec passage PAYMENT_DENIED dans l historique)
8. Parcours valide -> APPROVED -> PAYMENT_AUTHORIZED -> COMPLETED

## 7. Workflow BPMN

Le fichier BPMN est present et decrit un workflow complet avec:

- 2 pools: Customer, Insurance Company
- Gateways XOR pour decisions
- Gateways AND pour paralleliser notification et tracking
- Chemins d issue: approval, rejection, suspension

Fichier:

- workflow-orchestrator/src/main/resources/bpmn/insurance-claim-process.bpmn20.xml

## 8. APIs exposees

1. REST (claim-submission-service)
- POST /claims
- GET /claims/{claimId}
- GET /claims/health

2. SOAP (policy-validation-service)
- Operation ValidatePolicyRequest sur /ws

3. gRPC (fraud-detection-service)
- FraudDetectionService/DetectFraud

4. GraphQL (claim-tracking-service)
- Query claim(claimId)
- Query claimHistory(claimId)

## 9. Validation et demonstration

Le projet inclut un script de demonstration unifie:

- run-demo.sh

Ce script:

- build le projet
- demarre tous les services
- execute des scenarios visibles en terminal
- verifie les statuts attendus
- valide aussi la consultation GraphQL

Scenarios couverts:

1. approval -> COMPLETED
2. identity_rejected -> IDENTITY_REJECTED
3. policy_rejected -> POLICY_REJECTED
4. missing_documents -> SUSPENDED
5. invalid_documents -> DOCUMENTS_REJECTED
6. expert_rejected -> REJECTED
7. payment_authorization_failed -> REJECTED
8. high_fraud -> AUTO_REJECTED

Documentation API de test:

- API_TESTS.md

## 10. Livrables documentation

Livrables principaux disponibles:

- README.md (racine)
- API_TESTS.md
- RAPPORT_PROJET.md
- run-demo.sh
- BPMN XML

## 11. Point forts du projet

- Couverture complete du cycle metier
- Integration multi-protocoles (REST, SOAP, gRPC, GraphQL)
- Orchestration centralisee claire
- Scenarios de demo reproductibles
- Sortie terminal lisible pour presentation

## 12. Limites connues

- Les integrations partenaires sont simulees (choix pedagogique)
- Stockage in-memory (pas de persistance base de donnees)
- L execution runtime est pilotee principalement par la logique Java d orchestration, avec BPMN fourni comme design workflow

## 13. Conclusion

Le projet est fonctionnel, presentable et conforme aux attentes d un projet de cours sur le traitement de sinistres de bout en bout.

Il demontre:

- une architecture microservices pragmatique
- un workflow metier complet avec decisions et chemins alternatifs
- l usage coherent de plusieurs technologies d API
- une capacite de demonstration fiable via un script unique.
