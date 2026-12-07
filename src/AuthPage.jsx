import { useState } from 'react';

export default function AuthPage({ request, onAuthenticated }) {
  const [mode, setMode] = useState('login');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [form, setForm] = useState({ name: '', email: '', phone: '', password: '', confirmPassword: '' });
  const register = mode === 'register';

  function update(key, value) {
    setForm((current) => ({ ...current, [key]: value }));
  }

  async function submit(event) {
    event.preventDefault();
    setError('');
    if (register && form.password !== form.confirmPassword) {
      setError('Those passwords do not match. Try again.');
      return;
    }
    setBusy(true);
    try {
      const payload = register
        ? { name: form.name, email: form.email, phone: form.phone, password: form.password }
        : { email: form.email, password: form.password };
      const result = await request(`/users/${register ? 'register' : 'login'}`, {
        method: 'POST', body: JSON.stringify(payload),
      });
      onAuthenticated(result);
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className="auth-shell">
      <section className="auth-story">
        <a className="brand auth-brand" href="#home" aria-label="RideSync home"><span className="brand-mark">R</span><span>Ride<span className="brand-accent">Sync</span></span></a>
        <div className="auth-story-copy">
          <span className="eyebrow"><span className="eyebrow-dot" /> EVERY ROAD FEELS SHORTER TOGETHER</span>
          <h1>Find your<br />people.<br /><em>Share the road.</em></h1>
          <p>Find a seat, offer a ride, and make the trip part of the story.</p>
        </div>
        <div className="auth-art" aria-hidden="true">
          <div className="auth-sun" /><div className="auth-hill hill-one" /><div className="auth-hill hill-two" />
          <div className="auth-road" /><div className="auth-car"><i /><b /><b /></div>
          <span className="art-tag tag-top">TODAY’S PLAN</span><span className="art-tag tag-bottom">A better way to get there ↗</span>
        </div>
        <span className="auth-footnote">A little more together, every mile.</span>
      </section>

      <section className="auth-main">
        <div className="auth-card">
          <div className="auth-heading"><span className="eyebrow">WELCOME TO RIDESYNC</span><h2>{register ? 'Create your account' : 'Welcome back'}</h2><p>{register ? 'Set up your profile and find a ride that fits.' : 'Sign in to see your rides and bookings.'}</p></div>
          <div className="auth-switch" role="tablist" aria-label="Account access">
            <button type="button" role="tab" aria-selected={!register} className={!register ? 'selected' : ''} onClick={() => { setMode('login'); setError(''); }}>Sign in</button>
            <button type="button" role="tab" aria-selected={register} className={register ? 'selected' : ''} onClick={() => { setMode('register'); setError(''); }}>Create account</button>
          </div>
          {error && <div className="auth-error" role="alert">{error}</div>}
          <form className="auth-form" onSubmit={submit}>
            {register && <label>Your name<input autoComplete="name" required maxLength={120} value={form.name} onChange={(event) => update('name', event.target.value)} placeholder="Asha Kumar" /></label>}
            <label>Email address<input type="email" autoComplete="email" required value={form.email} onChange={(event) => update('email', event.target.value)} placeholder="you@example.com" /></label>
            {register && <label>Phone <span className="auth-optional">· optional</span><input type="tel" autoComplete="tel" value={form.phone} onChange={(event) => update('phone', event.target.value)} placeholder="Your number" /></label>}
            <label>Password<input type="password" autoComplete={register ? 'new-password' : 'current-password'} minLength={8} maxLength={72} required value={form.password} onChange={(event) => update('password', event.target.value)} placeholder={register ? 'At least 8 characters' : 'Enter your password'} /></label>
            {register && <label>Confirm password<input type="password" autoComplete="new-password" minLength={8} maxLength={72} required value={form.confirmPassword} onChange={(event) => update('confirmPassword', event.target.value)} placeholder="Type it once more" /></label>}
            <button className="button button-dark auth-submit" disabled={busy}>{busy ? 'Please wait…' : register ? 'Create account' : 'Sign in'}<span aria-hidden="true">→</span></button>
          </form>
          <div className="auth-privacy"><span>✳</span><p>Your password is stored securely as a one-way hash. Your sign-in lasts one day on this device.</p></div>
        </div>
        <footer className="auth-footer">By continuing, you agree to use RideSync respectfully and safely.</footer>
      </section>
    </main>
  );
}
