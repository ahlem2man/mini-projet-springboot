import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, Subject } from 'rxjs';

export interface AgentResponse {
  message: string;
  conversationId: string;
  hasToolCalls?: boolean;
  tokensUsed?: number;
}

@Injectable({ providedIn: 'root' })
export class ChatService {
  // URL vers la Gateway (port actuel: 9191)
  private apiUrl = 'http://localhost:9191/api/agent/chat';
  private streamUrl = 'http://localhost:9191/api/agent/stream';
  private historyUrl = 'http://localhost:9191/api/agent/history';
  private conversationId: string = 'session_' + Date.now();
  private userId: string = 'user_angular';

  constructor(private http: HttpClient) {}

  /**
   * Chat simple avec réponse complète
   */
  askAgent(prompt: string): Observable<AgentResponse> {
    const payload = {
      message: prompt,
      conversationId: this.conversationId,
      userId: this.userId
    };
    return this.http.post<AgentResponse>(this.apiUrl, payload);
  }

  /**
   * Chat avec streaming SSE des réponses
   */
  askAgentWithStream(prompt: string): Observable<string> {
    const streamSubject = new Subject<string>();
    
    // Récupérer le token JWT depuis localStorage
    const token = localStorage.getItem('jwt_token');
    
    // Construire l'URL avec le token en query parameter (EventSource ne supporte pas les headers)
    const url = `${this.streamUrl}?message=${encodeURIComponent(prompt)}&conversationId=${this.conversationId}&userId=${this.userId}&token=${token}`;
    
    // Utiliser EventSource pour le streaming SSE
    const eventSource = new EventSource(url);
    
    eventSource.addEventListener('message', (event) => {
      const chunk = event.data;
      if (chunk) {
        streamSubject.next(chunk);
      }
    });
    
    eventSource.addEventListener('end', () => {
      eventSource.close();
      streamSubject.complete();
    });
    
    eventSource.addEventListener('error', (error) => {
      eventSource.close();
      streamSubject.error(error);
    });
    
    return streamSubject.asObservable();
  }

  /**
   * Récupérer l'historique de la conversation
   */
  getConversationHistory(): Observable<any[]> {
    return this.http.get<any[]>(`${this.historyUrl}/${this.conversationId}`);
  }

  /**
   * Récupérer les outils disponibles
   */
  getAvailableTools(): Observable<any[]> {
    return this.http.get<any[]>('http://localhost:8888/api/agent/tools');
  }

  /**
   * Réinitialiser la conversation
   */
  resetConversation(): void {
    this.conversationId = 'session_' + Date.now();
  }

  getConversationId(): string {
    return this.conversationId;
  }
}