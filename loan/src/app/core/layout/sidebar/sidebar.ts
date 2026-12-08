  import { Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../../auth/auth.service';

interface MenuItem {
  label: string;
  icon: string;
  route: string;
  exact?: boolean;
}

interface MenuSection {
  title: string;
  items: MenuItem[];
}

@Component({
  selector: 'app-sidebar',
  standalone: true,
  imports: [RouterLink, RouterLinkActive],
  templateUrl: './sidebar.html',
  styleUrl: './sidebar.css',
})
export class Sidebar {
  private readonly auth = inject(AuthService);

  readonly profileLabel = this.auth.getPrimaryProfileLabel();

  readonly sections = computed<MenuSection[]>(() => {
    if (this.auth.isClientOnly()) {
      return [
        {
          title: 'Mon espace',
          items: [
            {
              label: 'Mes demandes',
              icon: '📁',
              route: '/credits',
              exact: true,
            },
            {
              label: 'Nouvelle demande',
              icon: '➕',
              route: '/credits/new',
              exact: true,
            },
            {
              label: 'Simuler un crédit',
              icon: '🧮',
              route: '/credits/simulator',
              exact: true,
            },
          ],
        },
      ];
    }

  if(this.auth.isAdmin()){
       return [
           {
                   title: 'Menu principal',
                   items: [
                     { label: 'Accueil', icon: '🏠', route: '/home', exact: true },
                     {
                       label: 'Suivi des crédits',
                       icon: '📁',
                       route: '/credits',
                       exact: true,
                     },
                   ],
                 },
                 {
                   title: 'Gestion',
                   items: [
                     { label: 'Clients', icon: '👥', route: '/clients' },
                     { label: 'Documents', icon: '📄', route: '/documents' },
                     { label: 'Rapports', icon: '📊', route: '/reports' },
                   ],
                 },
                 {
                   title: 'Configuration',
                   items: [{ label: 'Paramètres', icon: '⚙️', route: '/settings' }],
                 },
               ];

      }

    // Manager / KYC / Advisor / Admin : liste sans saisie
    const sections: MenuSection[] = [
      {
        title: 'Menu principal',
        items: [
          { label: 'Accueil', icon: '🏠', route: '/home', exact: true },
          {
            label: 'Suivi des crédits',
            icon: '📁',
            route: '/credits',
            exact: true,
          },
        ],
      }
    ];

    return sections;
  });
}
