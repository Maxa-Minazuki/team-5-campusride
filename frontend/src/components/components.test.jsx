import { describe, expect, it } from 'vitest';
import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { I18nProvider } from '../i18n/I18nProvider';
import { SeatDots } from './SeatDots';
import { TripTicket, formatDistance } from './TripTicket';
import { shorten } from './AddressPicker';
import { systemText } from '../pages/trip/ChatPanel';
import { translate } from '../i18n/I18nProvider';

const trip = {
  id: 7,
  departureTime: '2026-12-07T03:10:00Z',
  origin: { address: 'мкр. Орбита-1', lat: 43.2, lng: 76.89 },
  destination: { address: 'Главный корпус', lat: 43.25, lng: 76.94 },
  pricePerSeat: 400,
  totalSeats: 4,
  availableSeats: 1,
  status: 'OPEN',
  distanceMeters: 1250,
  driver: { id: 1, fullName: 'Айдар Сейітов', rating: 4.8, ratingCount: 5 },
  vehicle: { make: 'Toyota', model: 'Camry' },
};

function renderWithProviders(ui) {
  return render(
    <MemoryRouter>
      <I18nProvider>{ui}</I18nProvider>
    </MemoryRouter>,
  );
}

describe('SeatDots', () => {
  it('draws taken and free seats', () => {
    const { container } = renderWithProviders(<SeatDots total={4} free={1} />);
    expect(container.querySelectorAll('.seat--taken')).toHaveLength(3);
    expect(container.querySelectorAll('.seat--free')).toHaveLength(1);
    expect(screen.getByText('1 орын бос')).toBeInTheDocument();
  });

  it('says the trip is full when no seat is free', () => {
    renderWithProviders(<SeatDots total={2} free={0} />);
    expect(screen.getByText('Орын жоқ')).toBeInTheDocument();
  });
});

describe('TripTicket', () => {
  it('shows route, Almaty time, price, driver rating and distance', () => {
    renderWithProviders(<TripTicket trip={trip} />);
    expect(screen.getByText('08:10')).toBeInTheDocument();
    expect(screen.getByText('мкр. Орбита-1')).toBeInTheDocument();
    expect(screen.getByText('Главный корпус')).toBeInTheDocument();
    expect(screen.getByText('400 ₸')).toBeInTheDocument();
    expect(screen.getByText('★ 4.8')).toBeInTheDocument();
    expect(screen.getByText('сізден 1.3 км')).toBeInTheDocument();
    expect(screen.getByRole('link')).toHaveAttribute('href', '/trips/7');
  });
});

describe('helpers', () => {
  it('formats distances in meters and kilometres', () => {
    const t = (key, params) => translate('ru', key, params);
    expect(formatDistance(t, 420)).toBe('420 м');
    expect(formatDistance(t, 3456)).toBe('3.5 км');
    expect(formatDistance(t, null)).toBeNull();
  });

  it('shortens long geocoder labels', () => {
    expect(shorten('проспект Абая, Жетысу, Алматы, 050000, Казахстан')).toBe('проспект Абая, Жетысу, Алматы');
  });

  it('translates system chat messages with the actor name', () => {
    const t = (key, params) => translate('kk', key, params);
    expect(systemText(t, 'PASSENGER_JOINED|Айгерім')).toBe('Айгерім сапарға қосылды');
    expect(systemText(t, 'TRIP_STARTED')).toBe('Сапар басталды');
  });
});
