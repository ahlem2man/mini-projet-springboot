import { Component, OnInit, ViewChild, ElementRef, AfterViewChecked } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CommonModule } from '@angular/common';
import { ChatService, AgentResponse } from '../../services/chat.service';

interface Message {
  role: 'user' | 'agent';
  content: string;
  timestamp?: Date;
}

@Component({
  selector: 'app-chat',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './chat.component.html',
  styleUrls: ['./chat.component.css']
})
export class ChatComponent implements OnInit, AfterViewChecked {
  @ViewChild('chatScroll') chatScroll!: ElementRef;

  userInput: string = '';
  messages: Message[] = [];
  isLoading: boolean = false;
  useStreaming: boolean = true; // Utiliser le streaming par défaut
  scrollToBottom = false;

  constructor(public chatService: ChatService) {}

  ngOnInit(): void {
    this.initializeChat();
    this.loadConversationHistory();
  }

  ngAfterViewChecked(): void {
    if (this.scrollToBottom) {
      this.scrollToBottomFunction();
      this.scrollToBottom = false;
    }
  }

  /**
   * Initialiser le chat avec un message de bienvenue
   */
  private initializeChat(): void {
    this.messages.push({
      role: 'agent',
      content: '👋 Bienvenue ! Je suis votre assistant IA. Comment puis-je vous aider ?',
      timestamp: new Date()
    });
  }

  /**
   * Charger l'historique de la conversation
   */
  private loadConversationHistory(): void {
    this.chatService.getConversationHistory().subscribe({
      next: (history: any[]) => {
        if (history && history.length > 0) {
          console.log('📖 Historique chargé:', history);
          // Optionnel: ajouter l'historique aux messages
        }
      },
      error: (err) => {
        console.warn('⚠️ Impossible de charger l\'historique:', err);
      }
    });
  }

  /**
   * Envoyer un message avec streaming
   */
  sendMessage(): void {
    if (!this.userInput.trim() || this.isLoading) return;

    const userMsg = this.userInput.trim();
    
    // Ajouter le message utilisateur
    this.messages.push({
      role: 'user',
      content: userMsg,
      timestamp: new Date()
    });
    
    this.userInput = '';
    this.isLoading = true;
    this.scrollToBottom = true;

    if (this.useStreaming) {
      this.sendMessageWithStreaming(userMsg);
    } else {
      this.sendMessageSimple(userMsg);
    }
  }

  /**
   * Envoyer un message avec streaming SSE
   */
  private sendMessageWithStreaming(userMsg: string): void {
    const agentMessage: Message = {
      role: 'agent',
      content: '',
      timestamp: new Date()
    };
    
    // Ajouter le message d'agent vide qui sera complété
    this.messages.push(agentMessage);
    this.scrollToBottom = true;

    this.chatService.askAgentWithStream(userMsg).subscribe({
      next: (chunk: string) => {
        // Ajouter chaque chunk au message de l'agent
        agentMessage.content += chunk;
        this.scrollToBottom = true;
      },
      error: (err) => {
        console.error('❌ Erreur streaming:', err);
        agentMessage.content = '❌ Erreur lors de la réception de la réponse. Veuillez réessayer.';
        this.isLoading = false;
      },
      complete: () => {
        console.log('✅ Streaming terminé');
        this.isLoading = false;
      }
    });
  }

  /**
   * Envoyer un message sans streaming (réponse complète)
   */
  private sendMessageSimple(userMsg: string): void {
    this.chatService.askAgent(userMsg).subscribe({
      next: (res: AgentResponse) => {
        console.log('📨 Réponse reçue:', res);
        
        this.messages.push({
          role: 'agent',
          content: res.message,
          timestamp: new Date()
        });
        
        this.isLoading = false;
        this.scrollToBottom = true;
      },
      error: (err) => {
        console.error('❌ Erreur:', err);
        
        let errorMsg = '❌ Erreur de connexion au serveur';
        if (err.status === 401) {
          errorMsg = '🔒 Session expirée. Veuillez vous reconnecter.';
        } else if (err.status === 0) {
          errorMsg = '🔌 Impossible de se connecter au serveur. Vérifiez que le backend est lancé.';
        }
        
        this.messages.push({
          role: 'agent',
          content: errorMsg,
          timestamp: new Date()
        });
        
        this.isLoading = false;
        this.scrollToBottom = true;
      }
    });
  }

  /**
   * Réinitialiser la conversation
   */
  clearChat(): void {
    this.messages = [
      {
        role: 'agent',
        content: '🔄 Conversation réinitialisée. Comment puis-je vous aider ?',
        timestamp: new Date()
      }
    ];
    this.chatService.resetConversation();
    this.userInput = '';
    this.isLoading = false;
    this.scrollToBottom = true;
  }

  /**
   * Bascule entre streaming et mode simple
   */
  toggleStreaming(): void {
    this.useStreaming = !this.useStreaming;
  }

  /**
   * Scroller automatiquement vers le bas
   */
  private scrollToBottomFunction(): void {
    try {
      if (this.chatScroll && this.chatScroll.nativeElement) {
        this.chatScroll.nativeElement.scrollTop = this.chatScroll.nativeElement.scrollHeight;
      }
    } catch (err) {
      console.warn('Erreur scroll:', err);
    }
  }
}