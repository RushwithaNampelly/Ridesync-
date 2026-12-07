import { useEffect, useState } from 'react';
import { MapContainer, Marker, Polyline, Popup, TileLayer, useMap } from 'react-leaflet';
import AuthPage from './AuthPage.jsx';

const API = '/api';

async function request(path, options = {}) {
  const token = localStorage.getItem('ridesync-token');
  const headers = { 'Content-Type': 'application/json', ...options.headers };
  if (token) headers.Authorization = `Bearer ${token}`;
  const response = await fetch(`${API}${path}`, { ...options, headers });
  if (!response.ok) {
    let message = `Request failed (${response.status})`;
    try {
      const body = await response.json();
      message = body.detail || body.message || body.error || message;
    } catch { /* Keep the status text when the server did not return JSON. */ }
    throw new Error(message);
  }
  if (response.status === 204) return null;
  return response.json();
}

function MapFocus({ points }) {
  const map = useMap();
  useEffect(() => {
    if (points.length > 1) map.fitBounds(points, { padding: [32, 32] });
    else if (points.length === 1) map.setView(points[0], 12);
  }, [map, points]);
  return null;
}

function RouteMap({ trip, coordinates }) {
  const routePoints = (coordinates || []).map(([longitude, latitude]) => [latitude, longitude]);
  const points = routePoints.length ? routePoints : [
    [trip.sourceLatitude, trip.sourceLongitude], [trip.destinationLatitude, trip.destinationLongitude],
  ];
  return (
    <div className="map-wrap">
      <MapContainer center={points[0]} zoom={6} scrollWheelZoom className="map">
        <TileLayer attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>' url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png" />
        <MapFocus points={points} />
        <Polyline positions={points} pathOptions={{ color: '#23775d', weight: 5 }} />
        <Marker position={[trip.sourceLatitude, trip.sourceLongitude]}><Popup>Pickup: {trip.source}</Popup></Marker>
        <Marker position={[trip.destinationLatitude, trip.destinationLongitude]}><Popup>Destination: {trip.destination}</Popup></Marker>
      </MapContainer>
    </div>
  );
}

function TripCard({ trip, user, onRoute, onMatches, onBook, matches, busy }) {
  const departure = trip.departureTime ? new Date(trip.departureTime) : null;
  const isOwner = trip.userId === user.id;
  return (
    <article className="trip-card">
      <div className="trip-head">
        <div className="route-title"><span>{trip.source}</span><i aria-hidden="true">→</i><span>{trip.destination}</span></div>
        <span className="seat-chip">{trip.availableSeats} {trip.availableSeats === 1 ? 'seat' : 'seats'} open</span>
      </div>
      <div className="trip-meta"><span>{departure ? departure.toLocaleString() : 'Departure time not set'}</span><span>{isOwner ? 'Your ride' : 'RideSync member'}</span></div>
      <div className="trip-actions">
        <button className="button button-light" onClick={() => onRoute(trip)}>View route</button>
        <button className="button button-outline" onClick={() => onMatches(trip)}>Find matches</button>
        <button className="button button-dark" disabled={busy || isOwner || trip.availableSeats < 1} onClick={() => onBook(trip)}>{isOwner ? 'Your ride' : 'Book ride'}</button>
      </div>
      {matches?.trip?.id === trip.id && (
        <div className="matches-box">
          <strong>{matches.items.length ? `${matches.items.length} possible matches` : 'No close matches yet'}</strong>
          {matches.items.map(({ trip: match, matchScore }) => <div className="match-row" key={match.id}><span>{match.source} → {match.destination}</span><span>{matchScore}% fit</span></div>)}
        </div>
      )}
    </article>
  );
}

function BookingCard({ booking, onCancel, busy }) {
  const date = booking.departureTime ? new Date(booking.departureTime) : null;
  const cancelled = booking.status === 'CANCELLED';
  return (
    <article className={`trip-card booking-card ${cancelled ? 'booking-cancelled' : ''}`}>
      <div className="trip-head"><div className="route-title"><span>{booking.source}</span><i aria-hidden="true">→</i><span>{booking.destination}</span></div><span className={`status-chip ${cancelled ? 'status-cancelled' : ''}`}>{cancelled ? 'Cancelled' : 'Confirmed'}</span></div>
      <div className="trip-meta"><span>{date ? date.toLocaleString() : ''}</span><span>{booking.seats} {booking.seats === 1 ? 'seat' : 'seats'} booked</span></div>
      {!cancelled && <div className="trip-actions"><button className="button button-outline" disabled={busy} onClick={() => onCancel(booking)}>Cancel booking</button></div>}
    </article>
  );
}

export default function App() {
  const [token, setToken] = useState(() => localStorage.getItem('ridesync-token'));
  const [user, setUser] = useState(() => {
    try { return JSON.parse(localStorage.getItem('ridesync-user') || 'null'); } catch { return null; }
  });
  const [authReady, setAuthReady] = useState(!localStorage.getItem('ridesync-token'));
  const [trips, setTrips] = useState([]);
  const [bookings, setBookings] = useState([]);
  const [tab, setTab] = useState('find');
  const [notice, setNotice] = useState(null);
  const [busy, setBusy] = useState(false);
  const [search, setSearch] = useState({ destination: '', day: '' });
  const [matches, setMatches] = useState(null);
  const [route, setRoute] = useState(null);
  const [selectedTrip, setSelectedTrip] = useState(null);
  const [bookingSeats, setBookingSeats] = useState(1);
  const [form, setForm] = useState({ source: '', destination: '', departureTime: '', availableSeats: 3 });

  useEffect(() => {
    if (!token) { setAuthReady(true); return; }
    request('/users/me').then((profile) => {
      setUser(profile);
      localStorage.setItem('ridesync-user', JSON.stringify(profile));
    }).catch(() => {
      localStorage.removeItem('ridesync-token');
      localStorage.removeItem('ridesync-user');
      setToken(null);
      setUser(null);
    }).finally(() => setAuthReady(true));
  }, []);

  useEffect(() => {
    loadTrips().catch((error) => setNotice({ type: 'error', text: `${error.message}. Check that the trip service is running.` }));
  }, []);

  async function loadTrips() {
    const result = await request('/trips');
    setTrips(result);
  }

  async function loadBookings() {
    const result = await request('/bookings/mine');
    setBookings(result);
  }

  function acceptSession(session) {
    localStorage.setItem('ridesync-token', session.token);
    localStorage.setItem('ridesync-user', JSON.stringify(session.user));
    setToken(session.token);
    setUser(session.user);
    setAuthReady(true);
    setTab('find');
    setNotice({ type: 'success', text: `Welcome, ${session.user.name}. Your dashboard is ready.` });
  }

  function signOut() {
    localStorage.removeItem('ridesync-token');
    localStorage.removeItem('ridesync-user');
    setToken(null);
    setUser(null);
    setTab('find');
    setBookings([]);
    setNotice(null);
  }

  function setFormField(key, value) {
    setForm((current) => ({ ...current, [key]: value }));
  }

  async function createTrip(event) {
    event.preventDefault();
    setBusy(true);
    setNotice(null);
    try {
      const saved = await request('/trips', {
        method: 'POST',
        body: JSON.stringify({ ...form, availableSeats: Number(form.availableSeats) }),
      });
      setNotice({ type: 'success', text: `Your ride is live. Pickup coordinates: ${saved.sourceLatitude}, ${saved.sourceLongitude}.` });
      setForm({ source: '', destination: '', departureTime: '', availableSeats: 3 });
      await loadTrips();
      setTab('find');
    } catch (error) { setNotice({ type: 'error', text: error.message }); }
    finally { setBusy(false); }
  }

  async function searchTrips(event) {
    event.preventDefault();
    setBusy(true);
    try {
      let result;
      if (search.destination.trim() && search.day) {
        const params = new URLSearchParams({ destination: search.destination.trim(), startTime: `${search.day}T00:00:00`, endTime: `${search.day}T23:59:59` });
        result = await request(`/trips/search/available?${params}`);
      } else if (search.destination.trim()) {
        result = await request(`/trips/search?${new URLSearchParams({ destination: search.destination.trim() })}`);
      } else result = await request('/trips');
      setTrips(result);
      setNotice({ type: 'success', text: `${result.length} ride${result.length === 1 ? '' : 's'} found.` });
    } catch (error) { setNotice({ type: 'error', text: error.message }); }
    finally { setBusy(false); }
  }

  async function findMatches(trip) {
    setBusy(true);
    try { setMatches({ trip, items: await request(`/trips/${trip.id}/matches`) }); }
    catch (error) { setNotice({ type: 'error', text: error.message }); }
    finally { setBusy(false); }
  }

  async function showRoute(trip) {
    setBusy(true);
    try {
      const params = new URLSearchParams({ startLat: trip.sourceLatitude, startLon: trip.sourceLongitude, endLat: trip.destinationLatitude, endLon: trip.destinationLongitude });
      setRoute({ trip, details: await request(`/routes?${params}`) });
      setNotice(null);
    } catch (error) { setNotice({ type: 'error', text: error.message }); }
    finally { setBusy(false); }
  }

  async function confirmBooking(event) {
    event.preventDefault();
    if (!selectedTrip) return;
    setBusy(true);
    try {
      const booking = await request('/bookings', { method: 'POST', body: JSON.stringify({ tripId: selectedTrip.id, seats: Number(bookingSeats) }) });
      setNotice({ type: 'success', text: `Ride booked: ${booking.source} → ${booking.destination}.` });
      setSelectedTrip(null);
      await loadTrips();
      await loadBookings();
    } catch (error) { setNotice({ type: 'error', text: error.message }); }
    finally { setBusy(false); }
  }

  async function cancelBooking(booking) {
    setBusy(true);
    try {
      await request(`/bookings/${booking.id}/cancel`, { method: 'POST' });
      setNotice({ type: 'success', text: 'Booking cancelled. The seats are available again.' });
      await loadBookings();
      await loadTrips();
    } catch (error) { setNotice({ type: 'error', text: error.message }); }
    finally { setBusy(false); }
  }

  async function openBookings() {
    setTab('bookings');
    setBusy(true);
    try { await loadBookings(); }
    catch (error) { setNotice({ type: 'error', text: error.message }); }
    finally { setBusy(false); }
  }

  if (!authReady) return <div className="auth-loading"><span className="brand-mark">R</span><p>Checking your RideSync session…</p></div>;
  if (!user || !token) return <AuthPage request={request} onAuthenticated={acceptSession} />;

  return (
    <div className="app-shell">
      <header className="topbar">
        <a className="brand" href="#top" aria-label="RideSync home"><span className="brand-mark">R</span><span>Ride<span className="brand-accent">Sync</span></span></a>
        <nav className="nav-links" aria-label="Main navigation">
          <button className={tab === 'find' ? 'nav-active' : ''} onClick={() => setTab('find')}>Find a ride</button>
          <button className={tab === 'bookings' ? 'nav-active' : ''} onClick={openBookings}>My bookings</button>
          <button className={tab === 'post' ? 'nav-active' : ''} onClick={() => setTab('post')}>Offer a ride</button>
        </nav>
        <button className="profile-button" onClick={signOut} title="Sign out"><span className="profile-dot">{user.name?.[0]?.toUpperCase()}</span>{user.name}<span className="signout-label">· Sign out</span></button>
      </header>

      <main id="top">
        <section className="hero">
          <div className="hero-copy">
            <span className="eyebrow"><span className="eyebrow-dot" /> BETTER RIDES, TOGETHER</span>
            <h1>Good journeys<br />are <em>shared.</em></h1>
            <p>Find people heading your way. Share the ride, split the distance, and make the road feel shorter.</p>
            <button className="button button-dark" onClick={() => { setTab('find'); document.getElementById('ride-list')?.scrollIntoView({ behavior: 'smooth' }); }}>Explore rides <span aria-hidden="true">↘</span></button>
          </div>
          <div className="hero-art" aria-hidden="true"><div className="sun" /><div className="road-line" /><div className="hill hill-back" /><div className="hill hill-front" /><div className="route-pill"><span className="route-pin">●</span><span>Shared routes<br /><b>start here</b></span></div><div className="car"><span className="car-window" /><span className="wheel wheel-a" /><span className="wheel wheel-b" /></div></div>
        </section>

        <section className="content-grid">
          <div className="main-column">
            {notice && <div role="status" className={`notice ${notice.type}`}>{notice.text}<button aria-label="Dismiss message" onClick={() => setNotice(null)}>×</button></div>}
            {tab === 'post' ? (
              <section className="panel">
                <div className="section-heading"><div><span className="eyebrow">SHARE YOUR JOURNEY</span><h2>Offer a ride</h2><p>Tell riders where you’re going. We’ll map your route when you post.</p></div></div>
                <form className="stack-form" onSubmit={createTrip}>
                  <label>Pickup location<input required maxLength={240} value={form.source} onChange={(event) => setFormField('source', event.target.value)} placeholder="City, area, or landmark" /></label>
                  <label>Destination<input required maxLength={240} value={form.destination} onChange={(event) => setFormField('destination', event.target.value)} placeholder="Where are you headed?" /></label>
                  <div className="form-row"><label>Departure<input required type="datetime-local" value={form.departureTime} onChange={(event) => setFormField('departureTime', event.target.value)} /></label><label>Open seats<input required type="number" min="1" max="8" value={form.availableSeats} onChange={(event) => setFormField('availableSeats', event.target.value)} /></label></div>
                  <button className="button button-dark" disabled={busy}>{busy ? 'Finding locations…' : 'Post this ride'}</button>
                </form>
              </section>
            ) : tab === 'bookings' ? (
              <section className="ride-list bookings-list">
                <div className="section-heading list-heading"><div><span className="eyebrow">YOUR JOURNEYS</span><h2>My bookings</h2><p>See your confirmed seats and manage your reservations.</p></div><button className="text-button" onClick={() => loadBookings().catch((error) => setNotice({ type: 'error', text: error.message }))}>Refresh</button></div>
                {bookings.length ? bookings.map((booking) => <BookingCard key={booking.id} booking={booking} onCancel={cancelBooking} busy={busy} />) : <div className="empty-state"><span className="empty-icon">↗</span><h3>No bookings yet</h3><p>Find a ride and reserve a seat to see it here.</p><button className="text-button" onClick={() => setTab('find')}>Find a ride →</button></div>}
              </section>
            ) : (
              <>
                <section className="search-panel">
                  <div className="section-heading"><div><span className="eyebrow">YOUR NEXT JOURNEY</span><h2>Find a ride</h2></div><span className="live-count">{trips.length} listed</span></div>
                  <form className="search-form" onSubmit={searchTrips}>
                    <label><span>Going to</span><input value={search.destination} onChange={(event) => setSearch({ ...search, destination: event.target.value })} placeholder="Try Hyderabad" /></label>
                    <label><span>Travel date</span><input type="date" value={search.day} onChange={(event) => setSearch({ ...search, day: event.target.value })} /></label>
                    <button className="button button-dark" disabled={busy}>Search</button>
                  </form>
                </section>
                <section className="ride-list" id="ride-list">
                  <div className="section-heading list-heading"><div><span className="eyebrow">COMMUNITY RIDES</span><h2>{search.destination ? `Rides to ${search.destination}` : 'Recent rides'}</h2></div><button className="text-button" onClick={() => { setSearch({ destination: '', day: '' }); loadTrips().catch((error) => setNotice({ type: 'error', text: error.message })); }}>Reset</button></div>
                  {trips.length ? trips.map((trip) => <TripCard key={trip.id} trip={trip} user={user} onRoute={showRoute} onMatches={findMatches} onBook={(selected) => { setBookingSeats(1); setSelectedTrip(selected); }} matches={matches} busy={busy} />) : <div className="empty-state"><span className="empty-icon">↗</span><h3>No rides found yet</h3><p>Try another destination or be the first to offer a ride.</p><button className="text-button" onClick={() => setTab('post')}>Offer a ride →</button></div>}
                </section>
              </>
            )}
          </div>

          <aside className="side-column">
            <section className="side-card map-card"><span className="eyebrow">THE WAY AHEAD</span>{route ? <><h3>{route.trip.source} <span>→</span> {route.trip.destination}</h3><div className="route-stats"><span><b>{route.details.distanceKm.toFixed(1)}</b> km</span><span><b>{Math.round(route.details.durationMinutes)}</b> min</span></div><RouteMap trip={route.trip} coordinates={route.details.coordinates} /><button className="text-button close-map" onClick={() => setRoute(null)}>Close map</button></> : <><div className="map-placeholder"><span className="map-path">⌁</span><span className="map-pin pin-one">●</span><span className="map-pin pin-two">●</span></div><h3>Your route, clearly mapped.</h3><p>Choose a ride to see its driving distance and route.</p></>}</section>
            <section className="side-card tip-card"><span className="tip-icon">✳</span><span className="eyebrow">A LITTLE TIP</span><h3>Meet at a clear pickup point.</h3><p>A familiar landmark makes it easier for everyone to start the journey together.</p></section>
            <div className="footer-note">Maps © OpenStreetMap contributors</div>
          </aside>
        </section>
      </main>

      {selectedTrip && <div className="modal-backdrop" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget) setSelectedTrip(null); }}><section className="booking-modal" role="dialog" aria-modal="true" aria-labelledby="booking-title"><button className="modal-close" aria-label="Close" onClick={() => setSelectedTrip(null)}>×</button><span className="eyebrow">RESERVE YOUR SEAT</span><h2 id="booking-title">Book this ride</h2><p>{selectedTrip.source} <span>→</span> {selectedTrip.destination}</p><label>Seats to book<select value={bookingSeats} onChange={(event) => setBookingSeats(event.target.value)}>{Array.from({ length: Math.min(8, selectedTrip.availableSeats) }, (_, index) => <option value={index + 1} key={index + 1}>{index + 1} {index === 0 ? 'seat' : 'seats'}</option>)}</select></label><div className="booking-confirm-note">{selectedTrip.availableSeats} {selectedTrip.availableSeats === 1 ? 'seat is' : 'seats are'} currently available.</div><button className="button button-dark auth-submit" disabled={busy} onClick={confirmBooking}>{busy ? 'Booking…' : 'Confirm booking'}<span aria-hidden="true">→</span></button></section></div>}
    </div>
  );
}
