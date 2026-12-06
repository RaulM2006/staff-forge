import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ProjectService } from './project.service';
import {
  CreateProjectPositionRequest,
  CreateProjectRequest,
  Project,
  ProjectPosition
} from '../models/project.model';

describe('ProjectService', () => {
  let service: ProjectService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });

    service = TestBed.inject(ProjectService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('should fetch all projects via GET /api/projects', () => {
    const mockProjects: Project[] = [
      {
        id: 1,
        name: 'Apollo',
        description: 'Cloud platform',
        startDate: '2026-01-01',
        endDate: '2026-12-31',
        status: 'ACTIVE',
        positions: []
      }
    ];

    service.getProjects().subscribe((projects) => {
      expect(projects).toEqual(mockProjects);
    });

    const req = httpMock.expectOne('/api/projects');
    expect(req.request.method).toBe('GET');
    req.flush(mockProjects);
  });

  it('should create a project via POST /api/projects', () => {
    const payload: CreateProjectRequest = {
      name: 'Orion',
      description: 'AI matching engine',
      startDate: '2026-03-01',
      endDate: '2026-09-01',
      status: 'ACTIVE'
    };

    const created: Project = {
      id: 10,
      name: 'Orion',
      description: 'AI matching engine',
      startDate: '2026-03-01',
      endDate: '2026-09-01',
      status: 'ACTIVE',
      positions: []
    };

    service.createProject(payload).subscribe((result) => {
      expect(result).toEqual(created);
    });

    const req = httpMock.expectOne('/api/projects');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(payload);
    req.flush(created);
  });

  it('should add a position to a project via POST /api/projects/:id/positions', () => {
    const payload: CreateProjectPositionRequest = {
      title: 'Backend Engineer',
      description: 'Java & Spring Boot',
      seniorityLevel: 'SENIOR'
    };

    const createdPosition: ProjectPosition = {
      id: 42,
      title: 'Backend Engineer',
      description: 'Java & Spring Boot',
      seniorityLevel: 'SENIOR'
    };

    service.addPosition(10, payload).subscribe((result) => {
      expect(result).toEqual(createdPosition);
    });

    const req = httpMock.expectOne('/api/projects/10/positions');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(payload);
    req.flush(createdPosition);
  });
});
