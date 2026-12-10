import { TestBed } from '@angular/core/testing';
import { describe, expect, it } from 'vitest';
import { CompassComponent } from './compass.component';

describe('CompassComponent', () => {
  it.each([
    ['NORTH', 0], ['EAST', 90], ['SOUTH', 180], ['WEST', 270]
  ] as const)('rotates an upward arrow for %s', async (bearing, rotation) => {
    await TestBed.configureTestingModule({ imports: [CompassComponent] }).compileComponents();
    const fixture = TestBed.createComponent(CompassComponent);
    fixture.componentRef.setInput('bearing', bearing);
    fixture.detectChanges();
    const arrow: SVGElement | null = fixture.nativeElement.querySelector('.compass-arrow');
    expect(arrow?.style.transform).toBe(`rotate(${rotation}deg)`);
  });

  it('renders ARRIVED as a distinct arrival state, not a rotation', async () => {
    await TestBed.configureTestingModule({ imports: [CompassComponent] }).compileComponents();
    const fixture = TestBed.createComponent(CompassComponent);
    fixture.componentRef.setInput('bearing', 'ARRIVED');
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('.arrival-mark')).not.toBeNull();
    expect(fixture.nativeElement.querySelector('.compass-arrow')).toBeNull();
    expect(fixture.nativeElement.textContent).toContain('EXIT REACHED');
  });
});
