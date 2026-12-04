import { Component } from '@angular/core';
import { PageHeader } from '../../shared/components/page-header/page-header';
import { Panel } from '../../shared/components/panel/panel';

@Component({
  selector: 'app-settings-page',
  standalone: true,
  imports: [PageHeader, Panel],
  templateUrl: './settings.page.html',
  styleUrl: './settings.page.css',
})
export class SettingsPage {}
