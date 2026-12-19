import { Injectable, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { TranslocoService } from '@jsverse/transloco';

const LANGUAGE_KEY = 'yoofinans.lang';

// Idioma de la interfaz (es o en): recuerda la elección en localStorage y la aplica al arrancar
@Injectable({ providedIn: 'root' })
export class LanguageService {
  private readonly transloco = inject(TranslocoService);

  readonly current = toSignal(this.transloco.langChanges$, { initialValue: this.transloco.getActiveLang() });

  // Idioma al que cambiaría el botón, en mayúsculas para mostrarlo
  readonly otherLabel = computed(() => (this.current() === 'es' ? 'EN' : 'ES'));

  constructor() {
    const stored = this.readStored();
    if (stored) {
      this.apply(stored);
    }
  }

  // Alterna entre español e inglés
  toggle(): void {
    this.apply(this.current() === 'es' ? 'en' : 'es');
  }

  // Cambia el idioma activo, el atributo lang del documento y lo guarda
  private apply(lang: 'es' | 'en'): void {
    this.transloco.setActiveLang(lang);
    document.documentElement.lang = lang;
    try {
      localStorage.setItem(LANGUAGE_KEY, lang);
    } catch {
      // Sin almacenamiento: el idioma vuelve al de por defecto al recargar
    }
  }

  private readStored(): 'es' | 'en' | null {
    try {
      const value = localStorage.getItem(LANGUAGE_KEY);
      return value === 'es' || value === 'en' ? value : null;
    } catch {
      return null;
    }
  }
}