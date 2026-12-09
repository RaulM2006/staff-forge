import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  CreateProjectPositionRequest,
  CreateProjectRequest,
  EngineerMatch,
  Project,
  ProjectPosition
} from '../models/project.model';

@Injectable({
  providedIn: 'root'
})
export class ProjectService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/projects';

  getProjects(): Observable<Project[]> {
    return this.http.get<Project[]>(this.baseUrl);
  }

  createProject(payload: CreateProjectRequest): Observable<Project> {
    return this.http.post<Project>(this.baseUrl, payload);
  }

  addPosition(projectId: number, payload: CreateProjectPositionRequest): Observable<ProjectPosition> {
    return this.http.post<ProjectPosition>(`${this.baseUrl}/${projectId}/positions`, payload);
  }

  getPositionMatches(positionId: number): Observable<EngineerMatch[]> {
    return this.http.get<EngineerMatch[]>(`${this.baseUrl}/positions/${positionId}/matches`);
  }
}
