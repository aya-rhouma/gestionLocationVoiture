# Gestion de location de voitures

Application composée d’un backend Spring Boot et d’un frontend Angular.

## Prérequis

- Java 17 ou supérieur
- Node.js et npm
- MySQL démarré

Le backend utilise par défaut la base `location_voiture` et les identifiants MySQL `root` / `root`. Modifiez `src/main/resources/application.properties` si votre configuration MySQL est différente.

## Démarrer le backend

Depuis la racine du projet, ouvrez un terminal PowerShell. Définissez une clé JWT Base64 de 32 octets, puis démarrez Spring Boot :

```powershell
$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$env:JWT_SECRET = [Convert]::ToBase64String($bytes)
.\mvnw.cmd spring-boot:run
```

Laissez ce terminal ouvert. Le backend écoute sur `http://localhost:8081`.

La clé générée reste disponible dans ce terminal pendant sa session. Si vous redémarrez le backend dans une nouvelle session, générez une nouvelle clé ou définissez une valeur `JWT_SECRET` persistante.

## Démarrer le frontend

Dans un deuxième terminal, depuis la racine du projet :

```powershell
cd frontend
npm install
npm start
```

Ouvrez ensuite `http://localhost:4200` dans votre navigateur.
