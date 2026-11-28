# Modèle de données — gestion de location de voitures

Le diagramme ci-dessous décrit les relations du modèle JPA. Les champs ajoutés
au modèle physique sont matérialisés par les attributs des entités.

```mermaid
erDiagram
    UTILISATEUR }o--o{ ROLE : possede
    UTILISATEUR ||--o| CLIENT : profil
    UTILISATEUR ||--o| AGENT : profil
    UTILISATEUR }o--o| AGENCE : agence_souhaitee
    AGENCE ||--o{ AGENT : affecte
    AGENCE ||--o{ VEHICULE : heberge
    CATEGORIE ||--o{ VEHICULE : classe
    CATEGORIE ||--o{ TARIF_SAISONNIER : tarif
    CLIENT ||--o{ RESERVATION : effectue
    VEHICULE ||--o{ RESERVATION : concerne
    AGENCE ||--o{ RESERVATION : depart
    AGENCE ||--o{ RESERVATION : retour
    RESERVATION ||--o| CONTRAT : genere
    RESERVATION ||--o{ PAIEMENT : regle
    RESERVATION ||--o{ LIGNE_OPTION : choisit
    OPTION ||--o{ LIGNE_OPTION : detaille
    VEHICULE ||--o{ MAINTENANCE : subit

    UTILISATEUR {
      bigint id PK
      varchar email UK
      varchar mot_de_passe
      boolean actif
      varchar role_demande
      bigint agence_demandee_id FK
    }
    ROLE {
      bigint id PK
      varchar nom UK
    }
    CLIENT {
      bigint id PK
      bigint utilisateur_id FK_UK
      varchar numero_permis UK
      varchar nom
      varchar prenom
      date date_naissance
      date date_obtention_permis
      boolean deleted
    }
    AGENT {
      bigint id PK
      bigint utilisateur_id FK_UK
      bigint agence_id FK
      varchar nom
    }
    AGENCE {
      bigint id PK
      varchar nom
      varchar ville
      varchar adresse
      varchar telephone
      varchar email
      decimal frais_transfert
    }
    CATEGORIE {
      bigint id PK
      varchar nom UK
      decimal tarif_journalier
      decimal caution
    }
    VEHICULE {
      bigint id PK
      varchar immatriculation UK
      varchar marque
      varchar modele
      int annee
      varchar boite_vitesse
      bigint agence_id FK
      bigint categorie_id FK
      int kilometrage
      varchar statut
      boolean deleted
    }
    RESERVATION {
      bigint id PK
      bigint client_id FK
      bigint vehicule_id FK
      bigint agence_depart_id FK
      bigint agence_retour_id FK
      datetime date_debut
      datetime date_fin
      varchar statut
      decimal prix_total
    }
    CONTRAT {
      bigint id PK
      bigint reservation_id FK_UK
      bigint agent_id FK
      varchar reference UK
      datetime date_remise
      datetime date_retour_effective
      int kilometrage_depart
      int kilometrage_retour
      int niveau_carburant_depart
      int niveau_carburant_retour
      varchar observations
    }
    PAIEMENT {
      bigint id PK
      bigint reservation_id FK
      decimal montant
      datetime date_paiement
      varchar type
      varchar mode
      varchar statut
    }
    OPTION {
      bigint id PK
      varchar nom UK
      decimal prix
      boolean tarif_journalier
    }
    LIGNE_OPTION {
      bigint id PK
      bigint reservation_id FK
      bigint option_id FK
      int quantite
      decimal prix_unitaire
    }
    MAINTENANCE {
      bigint id PK
      bigint vehicule_id FK
      varchar description
      date date_debut
      date date_fin
      int kilometrage
      varchar statut
    }
    TARIF_SAISONNIER {
      bigint id PK
      bigint categorie_id FK
      date date_debut
      date date_fin
      decimal coefficient
    }
```

## MLD relationnel résumé

- `utilisateurs(id, email, mot_de_passe, actif, role_demande, agence_demandee_id)`
- `roles(id, nom)` et `utilisateur_roles(utilisateur_id, role_id)`
- `clients(id, utilisateur_id, numero_permis, ..., deleted)`
- `agents(id, utilisateur_id, agence_id, nom)`
- `agences(id, nom, ville, adresse, telephone, email, frais_transfert)`
- `categories(id, nom, tarif_journalier, caution)`
- `vehicules(id, immatriculation, marque, modele, annee, boite_vitesse, agence_id, categorie_id, kilometrage, statut, deleted)`
- `reservations(id, client_id, vehicule_id, agence_depart_id, agence_retour_id, date_debut, date_fin, statut, prix_total, acompte_requis, acompte_paye, ...)`
- `contrats(id, reservation_id, agent_id, reference, date_remise, date_retour_effective, km_depart, km_retour, carburant_depart, carburant_retour, observations)`
- `paiements(id, reservation_id, montant, date_paiement, type, mode, statut)`
- `options(id, nom, prix, tarif_journalier)` et `lignes_options(id, reservation_id, option_id, quantite, prix_unitaire)`
- `maintenances(id, vehicule_id, description, date_debut, date_fin, kilometrage, statut)`
- `tarifs_saisonniers(id, categorie_id, nom, date_debut, date_fin, coefficient)`

Les clés étrangères indiquées par `*_id` matérialisent les relations du diagramme.
