import { Component, input } from '@angular/core';

@Component({
  selector: 'app-panel',
  standalone: true,
  templateUrl: './panel.html',
  styleUrl: './panel.css',
})
export class Panel {
  readonly title = input<string>('');
  readonly showHeader = input(false);
}
