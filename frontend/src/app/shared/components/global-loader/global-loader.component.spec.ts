import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';

import { LoadingService } from '../../../core/services/loading.service';
import { GlobalLoaderComponent } from './global-loader.component';

describe('GlobalLoaderComponent', () => {
  let fixture: ComponentFixture<GlobalLoaderComponent>;
  let loadingService: LoadingService;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [GlobalLoaderComponent]
    }).compileComponents();

    loadingService = TestBed.inject(LoadingService);
    fixture = TestBed.createComponent(GlobalLoaderComponent);
    fixture.detectChanges();
  });

  it('should hide the progress bar when idle', () => {
    expect(fixture.debugElement.query(By.css('.sf-global-loader'))).toBeNull();
  });

  it('should render the progress bar while requests are active', () => {
    loadingService.start();
    fixture.detectChanges();

    expect(fixture.debugElement.query(By.css('.sf-global-loader'))).toBeTruthy();

    loadingService.stop();
    fixture.detectChanges();

    expect(fixture.debugElement.query(By.css('.sf-global-loader'))).toBeNull();
  });
});
