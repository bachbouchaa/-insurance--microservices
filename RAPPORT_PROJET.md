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

- workflow-orchestrator/src/main/resources/processes/insurance-claim-flowable.bpmn20.xml

## 8. Modelisation du Workflow (BPMN)

### 8.1 Vue d ensemble

Le workflow est modelise en BPMN 2.0 et decrit l integralite du cycle de vie d un dossier de sinistre, depuis la soumission par le client jusqu a la decision finale.

Fichier source:

```
workflow-orchestrator/src/main/resources/processes/insurance-claim-flowable.bpmn20.xml
```

---

### 8.2 Pools et participants

Le diagramme utilise une collaboration BPMN avec deux pools distincts representant deux partenaires:

| Pool | ID BPMN | Rolle |
|------|---------|-------|
| Customer | Participant_Customer | Le client qui soumet le sinistre et recoit la decision finale |
| Insurance Company | Participant_Insurance | L assureur qui execute l integralite du traitement metier |

Les deux pools interagissent via des Message Flows:

- **Flow_Msg_SubmitClaim** : le client envoie la demande de sinistre a l assureur (REST)
- **Flow_Msg_FinalApproved** : l assureur notifie le client d une approbation
- **Flow_Msg_FinalRejected** : l assureur notifie le client d un rejet
- **Flow_Msg_FinalSuspended** : l assureur notifie le client d une suspension

---

### 8.3 Taches du processus Insurance Company

Les taches sont de type serviceTask, representant des appels logiciels automatiques:

| Ordre | Tache BPMN | Description | Technologie |
|-------|------------|-------------|-------------|
| 1 | Task_VerifyIdentity | Verification de l identite client | Interne |
| 2 | Task_ValidatePolicy | Validation de la police d assurance | SOAP |
| 3 | Task_DetectFraud | Detection du risque de fraude | gRPC |
| 4 | Task_EvaluateRules | Application des regles d eligibilite | Interne |
| 5 | Task_ReviewDocuments | Verification des documents fournis | Interne |
| 6 | Task_ExpertAssessment | Evaluation par un expert assurance | Interne |
| 7 | Task_CalculateCompensation | Calcul du montant de compensation | Interne |
| 8 | Task_AuthorizePayment | Autorisation du paiement | Interne |
| 9 | Task_NotifyCustomer* | Notification du client (3 variantes) | Interne |
| 10 | Task_UpdateTracking* | Mise a jour du suivi (GraphQL read model) | Interne |

---

### 8.4 Gateways utilisees

#### 8.4.1 Gateways XOR (exclusiveGateway)

Utilisees pour les decisions binaires ou ternaires a chaque etape critique:

| Gateway | Condition evaluee | Sorties possibles |
|---------|------------------|-------------------|
| Gateway_Identity | Identite verifiee ? | VERIFIED -> suite / FAILED -> rejet |
| Gateway_Policy | Police valide et couverte ? | VALID_COVERED -> suite / autre -> rejet |
| Gateway_Rules | Auto-rejet declenche ? | HIGH + montant > 5000 -> rejet / sinon -> suite |
| Gateway_Documents | Resultat revue documentaire | VALID -> suite / MISSING -> suspension / INVALID -> rejet |
| Gateway_Expert | Expert approuve ? | APPROVED -> suite / REJECTED -> rejet |
| Gateway_Payment | Paiement autorise ? | AUTHORIZED -> approbation / DENIED -> rejet |

#### 8.4.2 Gateways AND (parallelGateway)

Utilisees pour paralleliser la notification client et la mise a jour du suivi apres chaque decision finale:

| Gateway Split | Gateway Join | Usage |
|---------------|-------------|-------|
| Gateway_ParallelApproved_Split | Gateway_ParallelApproved_Join | Notifier + mettre a jour en parallele (chemin approbation) |
| Gateway_ParallelRejected_Split | Gateway_ParallelRejected_Join | Notifier + mettre a jour en parallele (chemin rejet) |
| Gateway_ParallelSuspended_Split | Gateway_ParallelSuspended_Join | Notifier + mettre a jour en parallele (chemin suspension) |

---

### 8.5 Chemins du workflow

#### Chemin 1 : Approbation (COMPLETED)

```
Start -> VerifyIdentity [VERIFIED] -> ValidatePolicy [VALID_COVERED]
      -> DetectFraud -> EvaluateRules [pas AUTO_REJECT]
      -> ReviewDocuments [VALID] -> ExpertAssessment [APPROVED]
      -> CalculateCompensation -> AuthorizePayment [AUTHORIZED]
      -> (AND) NotifyCustomerApproved + UpdateTrackingCompleted
      -> End_Approved
```

#### Chemin 2 : Rejet (REJECTED / AUTO_REJECTED / POLICY_REJECTED / IDENTITY_REJECTED)

Declenche par l une des conditions suivantes:

- Identite non verifiee (Gateway_Identity -> FAILED)
- Police invalide ou non couverte (Gateway_Policy -> echec)
- Fraude HIGH + montant > 5000 (Gateway_Rules -> AUTO_REJECT)
- Documents invalides (Gateway_Documents -> INVALID)
- Rejet expert (Gateway_Expert -> REJECTED)
- Paiement refuse (Gateway_Payment -> DENIED)

```
... [condition de rejet] -> Gateway_ParallelRejected_Split
      -> (AND) NotifyCustomerRejected + UpdateTrackingRejected
      -> End_Rejected
```

#### Chemin 3 : Suspension (SUSPENDED)

Declenche uniquement si les documents sont manquants:

```
... -> ReviewDocuments [MISSING] -> Gateway_ParallelSuspended_Split
      -> (AND) NotifyCustomerSuspended + UpdateTrackingSuspended
      -> End_Suspended
```

---

### 8.6 Etats finaux

| Etat Final | Fin BPMN | Condition |
|------------|----------|-----------|
| COMPLETED | End_Approved | Parcours complet sans anomalie |
| REJECTED | End_Rejected | Echec a n importe quelle etape critique |
| SUSPENDED | End_Suspended | Documents manquants |

---

### 8.7 Conformite aux exigences du cours

| Exigence | Satisfait | Detail |
|----------|-----------|--------|
| 2 pools minimum | Oui | Customer + Insurance Company |
| Interactions entre partenaires | Oui | 4 Message Flows entre les deux pools |
| Gateway XOR | Oui | 6 gateways XOR dans le processus |
| Gateway AND | Oui | 3 paires AND split/join pour paralleliser notification et suivi |
| Chemin approbation | Oui | End_Approved |
| Chemin rejet | Oui | End_Rejected (6 causes possibles) |
| Chemin suspension | Oui | End_Suspended |

---

## 9. APIs exposees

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

## 10. Validation et demonstration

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

## 11. Livrables documentation

Livrables principaux disponibles:

- README.md (racine)
- API_TESTS.md
- RAPPORT_PROJET.md
- run-demo.sh
- BPMN XML

## 12. Point forts du projet

- Couverture complete du cycle metier
- Integration multi-protocoles (REST, SOAP, gRPC, GraphQL)
- Orchestration centralisee claire
- Scenarios de demo reproductibles
- Sortie terminal lisible pour presentation

## 13. Limites connues

- Les integrations partenaires sont simulees (choix pedagogique)
- Stockage in-memory (pas de persistance base de donnees)
- L execution runtime est pilotee principalement par la logique Java d orchestration, avec BPMN fourni comme design workflow

## 14. Conclusion

Le projet est fonctionnel, presentable et conforme aux attentes d un projet de cours sur le traitement de sinistres de bout en bout.

Il demontre:

- une architecture microservices pragmatique
- un workflow metier complet avec decisions et chemins alternatifs
- l usage coherent de plusieurs technologies d API
- une capacite de demonstration fiable via un script unique.
