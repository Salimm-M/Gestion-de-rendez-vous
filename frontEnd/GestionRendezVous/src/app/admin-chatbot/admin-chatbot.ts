import { CommonModule } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { ChangeDetectorRef, Component, ElementRef, ViewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatIconModule } from '@angular/material/icon';

interface MessageChat {
  role: 'user' | 'assistant';
  texte: string;
  blocs?: BlocReponse[];
  actionsEnAttente?: ActionChat[];
}

interface ActionChat {
  token: string;
  description: string;
  enCours?: boolean;
  erreur?: string;
  terminee?: boolean;
}

interface ChatApiResponse {
  reponse: string;
  actionsEnAttente: ActionChat[];
}

interface BlocReponse {
  type: 'paragraph' | 'heading' | 'list' | 'table' | 'code';
  texte?: string;
  niveau?: number;
  elements?: string[];
  entetes?: string[];
  lignes?: string[][];
  numero?: boolean;
}

const API_URL = 'http://192.168.1.151:8091/api/admin/ai';

@Component({
  selector: 'app-admin-chatbot',
  standalone: true,
  imports: [CommonModule, FormsModule, MatIconModule],
  templateUrl: './admin-chatbot.html',
  styleUrl: './admin-chatbot.css'
})
export class AdminChatbotComponent {
  @ViewChild('conversation') private conversation?: ElementRef<HTMLElement>;

  messages: MessageChat[] = [{
    role: 'assistant',
    texte: 'Bonjour ! Je suis votre assistant médical. Comment puis-je vous aider ?'
  }];
  question = '';
  chargement = false;
  erreur = '';

  constructor(private http: HttpClient,private cdr: ChangeDetectorRef) {}

  envoyer(): void {
    const prompt = this.question.trim();
    if (!prompt || this.chargement) {
      return;
    }

    this.messages.push({ role: 'user', texte: prompt });
    this.question = '';
    this.chargement = true;
    this.erreur = '';
    this.defilerConversation();

    const contexte = this.messages
      .slice(-10)
      .map(message => `${message.role === 'user' ? 'Utilisateur' : 'Assistant'} : ${message.texte}`)
      .join('\n');
    this.http.post<ChatApiResponse>(`${API_URL}/ask`, { prompt: contexte }).subscribe({
      next: (resultat) => {
        this.messages.push({
          role: 'assistant',
          texte: resultat.reponse,
          blocs: this.formaterReponse(resultat.reponse),
          actionsEnAttente: resultat.actionsEnAttente
        });
        this.chargement = false;
        this.defilerConversation();
        this.cdr.detectChanges(); // Déclenche la détection des changements pour mettre à jour l'affichage
      },
      error: (error) => {
        this.chargement = false;
        this.erreur = error.status === 401 || error.status === 403
          ? 'Accès refusé. Connectez-vous avec un compte administrateur.'
          : 'Impossible de contacter l’assistant. Vérifiez le backend et sa configuration IA.';
      }
    });
  }

  confirmerAction(action: ActionChat): void {
    if (action.enCours || action.terminee) {
      return;
    }

    action.enCours = true;
    action.erreur = '';
    this.http.post(`${API_URL}/actions/${action.token}/confirmer`, {}, {
      responseType: 'text'
    }).subscribe({
      next: (reponse) => {
        action.enCours = false;
        action.terminee = true;
        this.messages.push({ role: 'user', texte: `Confirmation : ${action.description}` });
        this.messages.push({
          role: 'assistant',
          texte: reponse,
          blocs: this.formaterReponse(reponse)
        });
        this.defilerConversation();
        this.cdr.detectChanges(); // Déclenche la détection des changements pour mettre à jour l'affichage
      },
      error: (error) => {
        action.enCours = false;
        action.erreur = error.error?.message
          || 'L’action n’a pas pu être confirmée. Elle a peut-être déjà été traitée ou expiré.';
      }
    });
  }

  annulerAction(action: ActionChat): void {
    if (action.enCours || action.terminee) {
      return;
    }

    action.enCours = true;
    action.erreur = '';
    this.http.delete(`${API_URL}/actions/${action.token}`).subscribe({
      next: () => {
        action.enCours = false;
        action.terminee = true;
        this.messages.push({ role: 'user', texte: `Action annulée : ${action.description}` });
        this.messages.push({
          role: 'assistant',
          texte: 'D’accord, aucune modification n’a été effectuée.',
          blocs: [{ type: 'paragraph', texte: 'D’accord, aucune modification n’a été effectuée.' }]
        });
        this.defilerConversation();
      },
      error: () => {
        action.enCours = false;
        action.erreur = 'Impossible d’annuler cette action. Elle a peut-être déjà expiré.';
      }
    });
  }

  private formaterReponse(texte: string): BlocReponse[] {
    const lignes = texte.replace(/\r\n/g, '\n').split('\n');
    const blocs: BlocReponse[] = [];
    let index = 0;

    while (index < lignes.length) {
      const ligne = lignes[index].trim();
      if (!ligne) {
        index++;
        continue;
      }

      if (ligne.startsWith('```')) {
        const code: string[] = [];
        index++;
        while (index < lignes.length && !lignes[index].trim().startsWith('```')) {
          code.push(lignes[index]);
          index++;
        }
        blocs.push({ type: 'code', texte: code.join('\n') });
        index++;
        continue;
      }

      if (this.estLigneDeTableau(ligne) && index + 1 < lignes.length
        && this.estSeparateurTableau(lignes[index + 1])) {
        const entetes = this.lireCellules(ligne);
        const donnees: string[][] = [];
        index += 2;
        while (index < lignes.length && this.estLigneDeTableau(lignes[index].trim())) {
          donnees.push(this.lireCellules(lignes[index].trim()));
          index++;
        }
        blocs.push({ type: 'table', entetes, lignes: donnees });
        continue;
      }

      const titre = ligne.match(/^(#{1,3})\s+(.+)$/);
      if (titre) {
        blocs.push({ type: 'heading', texte: titre[2], niveau: titre[1].length });
        index++;
        continue;
      }

      const elementListe = this.lireElementListe(ligne);
      if (elementListe) {
        const elements: string[] = [];
        const numero = elementListe.numero;
        while (index < lignes.length) {
          const element = this.lireElementListe(lignes[index].trim());
          if (!element || element.numero !== numero) {
            break;
          }
          elements.push(element.texte);
          index++;
        }
        blocs.push({ type: 'list', elements, numero });
        continue;
      }

      const paragraphe: string[] = [];
      while (index < lignes.length && lignes[index].trim()
        && !this.commenceBloc(lignes, index)) {
        paragraphe.push(lignes[index].trim());
        index++;
      }
      if (paragraphe.length) {
        blocs.push({ type: 'paragraph', texte: paragraphe.join(' ') });
      } else {
        index++;
      }
    }

    return blocs;
  }

  private commenceBloc(lignes: string[], index: number): boolean {
    const ligne = lignes[index].trim();
    return ligne.startsWith('```')
      || /^#{1,3}\s+/.test(ligne)
      || !!this.lireElementListe(ligne)
      || (this.estLigneDeTableau(ligne)
        && index + 1 < lignes.length
        && this.estSeparateurTableau(lignes[index + 1]));
  }

  private lireElementListe(ligne: string): { texte: string; numero: boolean } | null {
    const correspondance = ligne.match(/^(?:[-*+]|\d+[.)])\s+(.+)$/);
    if (!correspondance) {
      return null;
    }
    return {
      texte: correspondance[1],
      numero: /^\d+[.)]/.test(ligne)
    };
  }

  private estLigneDeTableau(ligne: string): boolean {
    return ligne.includes('|');
  }

  private estSeparateurTableau(ligne: string): boolean {
    return /^\s*\|?[\s:|-]+\|?\s*$/.test(ligne) && ligne.includes('-');
  }

  private lireCellules(ligne: string): string[] {
    return ligne.trim().replace(/^\|/, '').replace(/\|$/, '')
      .split('|')
      .map(cellule => cellule.trim().replace(/^`|`$/g, ''));
  }

  private defilerConversation(): void {
    setTimeout(() => {
      const element = this.conversation?.nativeElement;
      if (element) {
        element.scrollTop = element.scrollHeight;
      }
    });
  }
}
