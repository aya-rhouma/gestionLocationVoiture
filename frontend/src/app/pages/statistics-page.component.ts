import { AfterViewInit, ChangeDetectorRef, Component, ElementRef, OnDestroy, OnInit, ViewChild, inject } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { Chart, registerables } from 'chart.js';
import { ApiService } from '../core/api.service';
import { Statistics } from '../core/models';
import { NotificationService } from '../core/notification.service';

Chart.register(...registerables);

@Component({
  selector: 'app-statistics-page',
  standalone: true,
  imports: [CurrencyPipe],
  template: `
    <div class="page-heading">
      <div><div class="eyebrow">PILOTAGE</div><h1>Vue d’ensemble</h1><p class="muted">Les indicateurs reflètent les données enregistrées dans la plateforme.</p></div>
      <button class="button button-outline" type="button" (click)="reload()">Actualiser ↻</button>
    </div>
    @if (loading) { <div class="loading-state"><span class="spinner"></span>Calcul des indicateurs…</div> }
    @if (statistics; as stats) {
      <div class="metric-grid">
        <article class="metric-card panel"><span class="metric-icon">↗</span><small>VALEUR DES RÉSERVATIONS</small><strong>{{ stats.chiffreAffaires | currency:'TND':'symbol':'1.3-3':'fr-TN' }}</strong><span>Montants confirmés ou terminés</span></article>
        <article class="metric-card panel"><span class="metric-icon">▤</span><small>RÉSERVATIONS</small><strong>{{ stats.nombreReservations }}</strong><span>{{ stats.reservationsActives }} actives</span></article>
        <article class="metric-card panel"><span class="metric-icon">▰</span><small>FLOTTE DISPONIBLE</small><strong>{{ stats.vehiculesDisponibles }}<em> / {{ stats.nombreVehicules }}</em></strong><span>Véhicules prêts à louer</span></article>
        <article class="metric-card panel"><span class="metric-icon">⚙</span><small>MAINTENANCE</small><strong>{{ stats.maintenancesEnCours }}</strong><span>Interventions ouvertes</span></article>
      </div>
      <div class="chart-grid">
        <section class="panel chart-panel"><div class="chart-heading"><div><div class="eyebrow">TENDANCE</div><h2>Réservations mensuelles</h2></div><span class="chart-period">12 derniers mois</span></div><canvas #monthlyCanvas aria-label="Graphique des réservations par mois"></canvas></section>
        <section class="panel chart-panel"><div class="chart-heading"><div><div class="eyebrow">RÉPARTITION</div><h2>Statuts des réservations</h2></div></div><canvas #statusCanvas aria-label="Graphique des statuts de réservation"></canvas></section>
      </div>
    }
  `,
})
export class StatisticsPageComponent implements OnInit, AfterViewInit, OnDestroy {
  private readonly api = inject(ApiService);
  private readonly notifications = inject(NotificationService);
  private readonly cdr = inject(ChangeDetectorRef);

  @ViewChild('monthlyCanvas') private monthlyCanvas?: ElementRef<HTMLCanvasElement>;
  @ViewChild('statusCanvas') private statusCanvas?: ElementRef<HTMLCanvasElement>;
  statistics: Statistics | null = null;
  loading = true;
  private monthlyChart: Chart<'bar', number[], string> | null = null;
  private statusChart: Chart<'doughnut', number[], string> | null = null;

  ngOnInit(): void {
    this.reload();
  }

  ngAfterViewInit(): void {
    this.drawCharts();
  }

  ngOnDestroy(): void {
    this.monthlyChart?.destroy();
    this.statusChart?.destroy();
  }

  reload(): void {
    this.loading = true;
    this.api.statistics().subscribe({
      next: (statistics) => {
        this.statistics = statistics;
        this.loading = false;
        this.cdr.markForCheck();
        setTimeout(() => this.drawCharts());
      },
      error: () => {
        this.loading = false;
        this.notifications.show('Impossible de charger les statistiques.', 'error');
        this.cdr.markForCheck();
      },
    });
  }

  private drawCharts(): void {
    if (!this.statistics || !this.monthlyCanvas || !this.statusCanvas) {
      return;
    }
    this.monthlyChart?.destroy();
    this.statusChart?.destroy();
    const statistics = this.statistics;
    const monthNames = statistics.evolutionMensuelle.map((entry) => {
      const [year, month] = entry.mois.split('-').map(Number);
      return new Intl.DateTimeFormat('fr-FR', { month: 'short' }).format(new Date(year, month - 1, 1));
    });
    this.monthlyChart = new Chart(this.monthlyCanvas.nativeElement, {
      type: 'bar',
      data: {
        labels: monthNames,
        datasets: [{
          label: 'Réservations',
          data: statistics.evolutionMensuelle.map((entry) => entry.reservations),
          backgroundColor: '#c4f06b',
          borderRadius: 7,
          maxBarThickness: 34,
        }],
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        plugins: { legend: { display: false } },
        scales: {
          x: { grid: { display: false }, ticks: { color: '#728077' } },
          y: { beginAtZero: true, grid: { color: '#edf0eb' }, ticks: { precision: 0, color: '#728077' } },
        },
      },
    });
    const labels = Object.keys(statistics.reservationsParStatut);
    this.statusChart = new Chart(this.statusCanvas.nativeElement, {
      type: 'doughnut',
      data: {
        labels,
        datasets: [{
          data: labels.map((label) => statistics.reservationsParStatut[label]),
          backgroundColor: ['#c4f06b', '#5a7650', '#1d3524', '#c4cfc5', '#de7770'],
          borderWidth: 0,
          hoverOffset: 6,
        }],
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        cutout: '68%',
        plugins: {
          legend: {
            position: 'bottom',
            labels: { usePointStyle: true, pointStyle: 'circle', padding: 18, color: '#5d6b61' },
          },
        },
      },
    });
  }
}
