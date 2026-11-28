export interface TokenResponse {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
}

export interface AuthProfile {
  email: string;
  nom: string | null;
  prenom: string | null;
  telephone: string | null;
  roles: string[];
  clientId: number | null;
  agentAgencyId: number | null;
  roleDemande?: 'AGENT' | 'GESTIONNAIRE_FLOTTE' | null;
}

export interface RoleRequest {
  utilisateurId: number;
  email: string;
  roleDemande: 'AGENT' | 'GESTIONNAIRE_FLOTTE';
  agenceDemandeeId: number | null;
  agenceNom: string | null;
  agenceVille: string | null;
  agenceAdresse: string | null;
  agenceTelephone: string | null;
  agenceEmail: string | null;
}

export interface Agency {
  id: number;
  nom: string;
  ville: string | null;
  adresse: string | null;
  telephone: string | null;
  email: string;
  fraisTransfert: number;
  proprietaireNom: string | null;
}

export interface VehicleCategory {
  id: number;
  nom: string;
  tarifJournalier: number;
  caution: number;
}

export interface RentalOption {
  id: number;
  nom: string;
  prix: number;
  tarifJournalier: boolean;
}

export interface AvailableVehicle {
  vehiculeId: number;
  marque: string;
  modele: string;
  categorie: string | null;
  carburant: string | null;
  nombrePlaces: number | null;
  prixEstime: number;
}

export interface Vehicle {
  id: number;
  marque: string;
  modele: string;
  immatriculation: string;
  prixJournalier: number;
  annee: number | null;
  boiteVitesse: string;
  categorieNom?: string | null;
  categorieId: number | null;
  agenceId: number | null;
  carburant: string | null;
  nombrePlaces: number | null;
  kilometrage: number;
}

export interface Reservation {
  id: number;
  clientId: number;
  vehiculeId: number;
  agenceDepartId: number;
  agenceRetourId: number;
  dateDebut: string;
  dateFin: string;
  statut: string;
  prixTotal: number;
  acompteRequis: number;
  contratId: number | null;
  referenceContrat: string | null;
  niveauCarburantDepart: number | null;
  niveauCarburantRetour: number | null;
  kilometrageDepart: number | null;
  kilometrageRetour: number | null;
  dateRetourEffective: string | null;
}

export interface ReservationPage {
  content: Reservation[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

export interface Maintenance {
  id: number;
  vehiculeId: number;
  description: string;
  dateDebut: string;
  dateFin: string | null;
  kilometrage: number | null;
  statut: string;
}

export interface MonthlyStatistics {
  mois: string;
  reservations: number;
  chiffreAffaires: number;
}

export interface Statistics {
  nombreReservations: number;
  reservationsActives: number;
  chiffreAffaires: number;
  nombreVehicules: number;
  vehiculesDisponibles: number;
  maintenancesEnCours: number;
  reservationsParStatut: Record<string, number>;
  evolutionMensuelle: MonthlyStatistics[];
}

export interface ClientDetails {
  nom: string;
  prenom: string;
  email: string;
  telephone: string;
  numeroPermis: string;
  dateNaissance: string;
  dateObtentionPermis: string;
}

export interface ReservationSimulation {
  nombreJours: number;
  prixTotal: number;
  acompteRequis: number;
}

export interface ToastMessage {
  text: string;
  type: 'success' | 'error' | 'info';
}
