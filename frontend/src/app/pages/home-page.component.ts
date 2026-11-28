import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-home-page',
  standalone: true,
  imports: [RouterLink],
  template: `
    <main class="landing">
      <header class="landing-header">
        <a class="brand" routerLink="/" aria-label="Accueil Location"><span class="brand-mark">L</span><span>LOCA<span class="brand-light">TION</span><small>FLOTTE & RÉSERVATIONS</small></span></a>
        <nav><a routerLink="/connexion">Connexion</a><a class="button button-primary" routerLink="/inscription">Créer un compte <span>→</span></a></nav>
      </header>
      <section class="landing-hero">
        <div class="landing-copy">
          <div class="eyebrow">VOTRE ROUTE, VOTRE RYTHME</div>
          <h1>La bonne voiture<br><span>pour chaque trajet.</span></h1>
          <p>Comparez les véhicules disponibles, choisissez vos dates et gérez votre réservation depuis un espace simple.</p>
          <div class="landing-actions"><a class="button button-primary" routerLink="/inscription">Commencer <span>→</span></a><a class="text-link" routerLink="/connexion">J’ai déjà un compte</a></div>
          <div class="landing-points"><span>✓ Disponibilités par date</span><span>✓ Agences de proximité</span><span>✓ Suivi de vos réservations</span></div>
        </div>
        <div class="landing-visual"><div class="landing-glow"></div><div class="landing-car">L</div><div class="landing-card"><small>LOCATION SIMPLIFIÉE</small><strong>Choisissez. Réservez. Partez.</strong></div></div>
      </section>
      <section class="landing-features">
        <article><span>01</span><h2>Explorez</h2><p>Consultez le parc automobile et filtrez selon vos dates.</p></article>
        <article><span>02</span><h2>Réservez</h2><p>Visualisez le tarif estimé et confirmez votre réservation.</p></article>
        <article><span>03</span><h2>Suivez</h2><p>Retrouvez vos locations et leur statut au même endroit.</p></article>
      </section>
      <footer class="landing-footer">LOCATION · Flotte & réservations</footer>
    </main>
  `,
  styleUrl: './home-page.component.scss',
})
export class HomePageComponent {}
