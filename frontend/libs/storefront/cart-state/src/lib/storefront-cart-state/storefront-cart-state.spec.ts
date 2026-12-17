import { ComponentFixture, TestBed } from '@angular/core/testing';
import { StorefrontCartState } from './storefront-cart-state';

describe('StorefrontCartState', () => {
  let component: StorefrontCartState;
  let fixture: ComponentFixture<StorefrontCartState>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [StorefrontCartState],
    }).compileComponents();

    fixture = TestBed.createComponent(StorefrontCartState);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
