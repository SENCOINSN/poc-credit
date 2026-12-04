import { Component } from '@angular/core';
import { PageHeader } from '../../shared/components/page-header/page-header';
import { Panel } from '../../shared/components/panel/panel';

@Component({
  selector: 'app-reports-page',
  standalone: true,
  imports: [PageHeader, Panel],
  templateUrl: './reports.page.html',
  styleUrl: './reports.page.css',
})
export class ReportsPage {}
