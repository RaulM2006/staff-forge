import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { AddSkillToProfileRequest, EmployeeSkill, Profile } from '../models/profile.model';

@Injectable({
  providedIn: 'root'
})
export class ProfileService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/profiles';

  getAllProfiles(): Observable<Profile[]> {
    return this.http.get<Profile[]>(this.baseUrl);
  }

  getMyProfile(): Observable<Profile> {
    return this.http.get<Profile>(`${this.baseUrl}/me`);
  }

  addSkill(payload: AddSkillToProfileRequest): Observable<EmployeeSkill> {
    return this.http.post<EmployeeSkill>(`${this.baseUrl}/me/skills`, payload);
  }

  removeSkill(skillId: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/me/skills/${skillId}`);
  }

  uploadResume(file: File): Observable<Profile> {
    const formData = new FormData();
    formData.append('file', file, file.name);
    return this.http.post<Profile>(`${this.baseUrl}/me/resume`, formData);
  }

  getMyResume(): Observable<Blob> {
    return this.http.get(`${this.baseUrl}/me/resume`, {
      responseType: 'blob'
    });
  }

  getEmployeeResume(userId: number): Observable<Blob> {
    return this.http.get(`${this.baseUrl}/${userId}/resume`, {
      responseType: 'blob'
    });
  }

  openResumeBlob(blob: Blob): boolean {
    if (typeof window === 'undefined') {
      return false;
    }

    const pdfBlob = blob.type === 'application/pdf'
      ? blob
      : new Blob([blob], { type: 'application/pdf' });
    const objectUrl = window.URL.createObjectURL(pdfBlob);
    const openedWindow = window.open(objectUrl, '_blank', 'noopener,noreferrer');

    setTimeout(() => {
      window.URL.revokeObjectURL(objectUrl);
    }, 60_000);

    return openedWindow !== null;
  }
}
