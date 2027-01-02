import { useEffect, useMemo, useState } from "react";

const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || "").replace(/\/+$/, "");

const categories = [
  ["", "All suites"],
  ["standard", "Standard room"],
  ["deluxe", "Deluxe room"],
  ["executive", "Executive room"],
  ["family-suite", "Family suite"],
  ["luxury-suite", "Luxury suite"],
  ["presidential-suite", "Presidential suite"],
];

const tomorrow = (days = 1) => {
  const date = new Date();
  date.setDate(date.getDate() + days);
  return date.toISOString().slice(0, 10);
};

function storedToken() {
  return sessionStorage.getItem("hotel-token") || localStorage.getItem("hotel-token");
}

function clearStoredSession() {
  for (const storage of [sessionStorage, localStorage]) {
    storage.removeItem("hotel-token");
    storage.removeItem("hotel-user");
    storage.removeItem("hotel-expires-at");
  }
}

function storeSession(result, rememberMe) {
  clearStoredSession();
  const storage = rememberMe ? localStorage : sessionStorage;
  storage.setItem("hotel-token", result.accessToken);
  storage.setItem("hotel-user", JSON.stringify(result.user));
  storage.setItem("hotel-expires-at", result.expiresAt);
}

function readStoredSession() {
  const storage = sessionStorage.getItem("hotel-token") ? sessionStorage : localStorage;
  try {
    const expiresAt = storage.getItem("hotel-expires-at");
    if (expiresAt && Date.parse(expiresAt) <= Date.now()) {
      clearStoredSession();
      return { user: null, expiresAt: null };
    }
    return {
      user: JSON.parse(storage.getItem("hotel-user")),
      expiresAt,
    };
  } catch {
    clearStoredSession();
    return { user: null, expiresAt: null };
  }
}

function PasswordField({ name, label, autoComplete, minLength, maxLength, required = true }) {
  const [visible, setVisible] = useState(false);
  return (
    <label>{label}<span className="password-control">
      <input name={name} type={visible ? "text" : "password"} autoComplete={autoComplete}
        minLength={minLength} maxLength={maxLength} required={required} />
      <button type="button" className="password-toggle" onClick={() => setVisible(!visible)}
        aria-label={`${visible ? "Hide" : "Show"} ${label.toLowerCase()}`}>
        {visible ? "Hide" : "Show"}
      </button>
    </span></label>
  );
}

async function request(path, options = {}) {
  const token = storedToken();
  const response = await fetch(`${API_BASE_URL}${path}`, {
    ...options,
    headers: {
      "Content-Type": "application/json",
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...options.headers,
    },
  });
  if (response.status === 401 && token) {
    window.dispatchEvent(new Event("hotel:session-expired"));
  }
  if (!response.ok) {
    const body = await response.json().catch(() => ({}));
    throw new Error(body.error || `Request failed (${response.status})`);
  }
  if (response.status === 204) return null;
  return response.json();
}

const money = (amount) => new Intl.NumberFormat("en-IN", { style: "currency", currency: "INR", maximumFractionDigits: 0 }).format(amount || 0);
const nightsBetween = (checkIn, checkOut) => {
  const start = new Date(`${checkIn}T00:00:00`);
  const end = new Date(`${checkOut}T00:00:00`);
  const nights = Math.round((end - start) / 86400000);
  return Number.isFinite(nights) && nights > 0 ? nights : 0;
};

export default function App() {
  const [initialSession] = useState(readStoredSession);
  const [user, setUser] = useState(initialSession.user);
  const [expiresAt, setExpiresAt] = useState(initialSession.expiresAt);
  const resetToken = new URLSearchParams(window.location.search).get("token");
  const [page, setPage] = useState("home");
  const [rooms, setRooms] = useState([]);
  const [reviews, setReviews] = useState([]);
  const [bookings, setBookings] = useState([]);
  const [dashboard, setDashboard] = useState(null);
  const [adminSection, setAdminSection] = useState("overview");
  const [adminRooms, setAdminRooms] = useState([]);
  const [adminCustomers, setAdminCustomers] = useState([]);
  const [adminEmployees, setAdminEmployees] = useState([]);
  const [adminPayments, setAdminPayments] = useState([]);
  const [receptionRooms, setReceptionRooms] = useState([]);
  const [notifications, setNotifications] = useState([]);
  const [roomDraft, setRoomDraft] = useState(null);
  const [dates, setDates] = useState({ checkIn: tomorrow(), checkOut: tomorrow(2), guests: 2, category: "" });
  const [modal, setModal] = useState(() => resetToken ? "reset" : "");
  const [editingProfile, setEditingProfile] = useState(false);
  const [mobileNavOpen, setMobileNavOpen] = useState(false);
  const [notice, setNotice] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  const isAdmin = user?.roles?.includes("ADMIN");
  const isReception = user?.roles?.includes("RECEPTIONIST");

  useEffect(() => {
    const expire = () => {
      clearStoredSession();
      setUser(null);
      setExpiresAt(null);
      setPage("home");
      setModal("");
      setNotice("Your session has expired. Please sign in again.");
    };
    window.addEventListener("hotel:session-expired", expire);
    return () => window.removeEventListener("hotel:session-expired", expire);
  }, []);

  useEffect(() => {
    if (!user || !expiresAt) return undefined;
    const delay = Date.parse(expiresAt) - Date.now();
    if (!Number.isFinite(delay) || delay <= 0) {
      window.dispatchEvent(new Event("hotel:session-expired"));
      return undefined;
    }
    const timer = window.setTimeout(() => window.dispatchEvent(new Event("hotel:session-expired")), delay);
    return () => window.clearTimeout(timer);
  }, [user, expiresAt]);

  useEffect(() => {
    if (page === "bookings" && !user) {
      setPage("home");
      setModal("login");
    } else if (page === "admin" && !isAdmin) {
      setPage("home");
      if (user) showError(new Error("Administrator access is required."));
    } else if (page === "reception" && !isReception && !isAdmin) {
      setPage("home");
      if (user) showError(new Error("Receptionist access is required."));
    }
  }, [page, user, isAdmin, isReception]);

  useEffect(() => {
    request("/api/rooms").then(setRooms).catch(() => setRooms([]));
    request("/api/reviews").then(setReviews).catch(() => setReviews([]));
  }, []);

  useEffect(() => {
    if (user) request("/api/notifications").then(setNotifications).catch(() => setNotifications([]));
  }, [user]);

  useEffect(() => {
    if (!user) return;
    if (page === "bookings") request("/api/bookings/my-bookings").then(setBookings).catch(showError);
    if (page === "admin" && isAdmin) {
      request("/api/admin/dashboard").then(setDashboard).catch(showError);
      if (adminSection === "rooms") request("/api/admin/rooms").then(setAdminRooms).catch(showError);
      if (adminSection === "customers") request("/api/admin/customers").then(setAdminCustomers).catch(showError);
      if (adminSection === "employees") request("/api/admin/employees").then(setAdminEmployees).catch(showError);
      if (adminSection === "payments") request("/api/admin/payments").then(setAdminPayments).catch(showError);
      if (adminSection === "bookings") request("/api/bookings").then(setBookings).catch(showError);
    }
    if (page === "reception" && (isReception || isAdmin)) {
      request("/api/bookings").then(setBookings).catch(showError);
      request("/api/rooms").then(setReceptionRooms).catch(showError);
    }
  }, [page, user, isAdmin, isReception, adminSection]);

  useEffect(() => {
    if (page !== "reception" || (!isReception && !isAdmin)) return;
    const query = new URLSearchParams({
      checkIn: dates.checkIn,
      checkOut: dates.checkOut,
      guests: String(dates.guests),
    });
    request(`/api/rooms/available?${query}`).then(setReceptionRooms).catch(showError);
  }, [page, isReception, isAdmin, dates.checkIn, dates.checkOut, dates.guests]);

  function showError(reason) {
    setError(reason.message || "Something went wrong.");
    setTimeout(() => setError(""), 5000);
  }

  async function searchRooms(event) {
    event?.preventDefault();
    if (!dates.checkIn || !dates.checkOut || dates.checkOut <= dates.checkIn) {
      showError(new Error("Choose an arrival and a departure date after the arrival."));
      return;
    }
    if (dates.checkIn <= new Date().toISOString().slice(0, 10)) {
      showError(new Error("Check-in must be in the future."));
      return;
    }
    setBusy(true);
    try {
      const query = new URLSearchParams({
        checkIn: dates.checkIn,
        checkOut: dates.checkOut,
        guests: dates.guests,
        ...(dates.category ? { category: dates.category } : {}),
      });
      setRooms(await request(`/api/rooms/available?${query}`));
      setPage("rooms");
    } catch (reason) { showError(reason); }
    finally { setBusy(false); }
  }

  async function authenticate(event) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const registering = modal === "register";
    const password = form.get("password");
    const rememberMe = form.get("rememberMe") === "on";
    if (registering && password !== form.get("confirmPassword")) {
      showError(new Error("Passwords do not match."));
      return;
    }
    setBusy(true);
    try {
      const path = registering ? "/api/auth/register" : "/api/auth/login";
      const body = {
        email: form.get("email"),
        password,
        ...(registering
          ? { fullName: form.get("fullName"), phone: form.get("phone") }
          : { rememberMe }),
      };
      const result = await request(path, { method: "POST", body: JSON.stringify(body) });
      storeSession(result, !registering && rememberMe);
      setUser(result.user);
      setExpiresAt(result.expiresAt);
      setModal("");
      setPage(result.user.roles?.includes("ADMIN") ? "admin"
        : result.user.roles?.includes("RECEPTIONIST") ? "reception" : "bookings");
      setNotice(`Welcome${result.user.fullName ? `, ${result.user.fullName.split(" ")[0]}` : ""}.`);
    } catch (reason) { showError(reason); }
    finally { setBusy(false); }
  }

  async function requestPasswordReset(event) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    setBusy(true);
    try {
      const result = await request("/api/auth/forgot-password", {
        method: "POST",
        body: JSON.stringify({ email: form.get("email") }),
      });
      setNotice(result.message);
      setModal("");
    } catch (reason) { showError(reason); }
    finally { setBusy(false); }
  }

  async function resetPassword(event) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    if (form.get("password") !== form.get("confirmPassword")) {
      showError(new Error("Passwords do not match."));
      return;
    }
    setBusy(true);
    try {
      await request("/api/auth/reset-password", {
        method: "POST",
        body: JSON.stringify({ token: resetToken, password: form.get("password") }),
      });
      window.history.replaceState({}, "", window.location.pathname);
      setNotice("Password reset. Please sign in with your new password.");
      setModal("login");
    } catch (reason) { showError(reason); }
    finally { setBusy(false); }
  }

  function logout() {
    clearStoredSession();
    setUser(null);
    setExpiresAt(null);
    setPage("home");
    setNotice("You have been signed out.");
  }

  async function bookRoom(room) {
    if (!user) { setModal("login"); return; }
    setBusy(true);
    try {
      const booking = await request("/api/bookings", {
        method: "POST",
        body: JSON.stringify({ roomId: room.id, checkIn: dates.checkIn, checkOut: dates.checkOut, guestCount: Number(dates.guests) }),
      });
      await request("/api/payments", {
        method: "POST",
        body: JSON.stringify({ bookingReference: booking.reference, method: "CARD" }),
      });
      setNotice(`Reservation confirmed. Reference ${booking.reference}.`);
      setPage("bookings");
    } catch (reason) { showError(reason); }
    finally { setBusy(false); }
  }

  async function cancelBooking(reference) {
    try {
      await request(`/api/bookings/${reference}/cancel`, { method: "PATCH" });
      setBookings(await request(isAdmin || isReception ? "/api/bookings" : "/api/bookings/my-bookings"));
      setNotice("Reservation cancelled.");
    } catch (reason) { showError(reason); }
  }

  async function submitReview(event, reference) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    try {
      await request(`/api/reviews/${reference}`, {
        method: "POST",
        body: JSON.stringify({ rating: Number(form.get("rating")), comment: form.get("comment") }),
      });
      setReviews(await request("/api/reviews"));
      setBookings(await request("/api/bookings/my-bookings"));
      setNotice("Thank you for sharing your experience.");
    } catch (reason) { showError(reason); }
  }

  async function saveProfile(event) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    try {
      const updated = await request("/api/users/me", {
        method: "PUT",
        body: JSON.stringify({ fullName: form.get("fullName"), phone: form.get("phone") || null }),
      });
      setUser(updated);
      const storage = sessionStorage.getItem("hotel-token") ? sessionStorage : localStorage;
      storage.setItem("hotel-user", JSON.stringify(updated));
      setEditingProfile(false);
      setNotice("Your profile has been updated.");
    } catch (reason) { showError(reason); }
  }

  async function changeStay(id, action) {
    try {
      await request(`/api/reception/bookings/${id}/${action}`, { method: "PATCH" });
      setBookings(await request("/api/bookings"));
      setNotice(`Guest ${action === "check-in" ? "checked in" : "checked out"}.`);
    } catch (reason) { showError(reason); }
  }

  async function createWalkIn(event) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const payload = Object.fromEntries(form.entries());
    payload.roomId = Number(payload.roomId);
    payload.guestCount = Number(payload.guestCount);
    try {
      await request("/api/reception/bookings", { method: "POST", body: JSON.stringify(payload) });
      setBookings(await request("/api/bookings"));
      event.currentTarget.reset();
      setNotice("Front-desk reservation confirmed.");
    } catch (reason) { showError(reason); }
  }

  async function saveRoom(event) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const body = {
      roomNumber: form.get("roomNumber"),
      categorySlug: form.get("categorySlug"),
      description: form.get("description"),
      pricePerNight: Number(form.get("pricePerNight")),
      maxGuests: Number(form.get("maxGuests")),
      status: form.get("status"),
      amenities: String(form.get("amenities")).split(",").map((value) => value.trim()).filter(Boolean),
      imageUrls: String(form.get("imageUrls")).split("\n").map((value) => value.trim()).filter(Boolean),
    };
    try {
      await request(roomDraft.id ? `/api/rooms/${roomDraft.id}` : "/api/rooms", {
        method: roomDraft.id ? "PUT" : "POST", body: JSON.stringify(body),
      });
      setRoomDraft(null);
      setAdminRooms(await request("/api/admin/rooms"));
      setNotice(roomDraft.id ? "Room details updated." : "Room added to inventory.");
    } catch (reason) { showError(reason); }
  }

  async function deleteRoom(id) {
    try {
      await request(`/api/rooms/${id}`, { method: "DELETE" });
      setAdminRooms(await request("/api/admin/rooms"));
      setNotice("Room removed from active inventory.");
    } catch (reason) { showError(reason); }
  }

  async function saveEmployee(event) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const payload = Object.fromEntries(form.entries());
    try {
      await request("/api/admin/employees", { method: "POST", body: JSON.stringify(payload) });
      setAdminEmployees(await request("/api/admin/employees"));
      event.currentTarget.reset();
      setNotice("Receptionist account created.");
    } catch (reason) { showError(reason); }
  }

  async function refundPayment(payment) {
    const amount = Number(payment.amount) - Number(payment.refundedAmount);
    if (amount <= 0) return;
    if (!window.confirm(`Refund ${money(amount)} for transaction ${payment.transactionReference}?`)) return;
    try {
      await request(`/api/payments/${payment.id}/refund`, {
        method: "POST", body: JSON.stringify({ amount }),
      });
      setAdminPayments(await request("/api/admin/payments"));
      setNotice("Simulated refund processed.");
    } catch (reason) { showError(reason); }
  }

  async function openNotifications() {
    try {
      setNotifications(await request("/api/notifications"));
      setModal("notifications");
    } catch (reason) { showError(reason); }
  }

  async function markNotificationRead(id) {
    try {
      await request(`/api/notifications/${id}/read`, { method: "PATCH" });
      setNotifications(await request("/api/notifications"));
    } catch (reason) { showError(reason); }
  }

  async function downloadInvoice(reference) {
    try {
      const response = await fetch(`${API_BASE_URL}/api/invoices/${reference}/download`, {
        headers: { Authorization: `Bearer ${storedToken()}` },
      });
      if (response.status === 401) {
        window.dispatchEvent(new Event("hotel:session-expired"));
        throw new Error("Your session has expired. Please sign in again.");
      }
      if (!response.ok) throw new Error("Invoice could not be downloaded.");
      const blob = await response.blob();
      const link = document.createElement("a");
      link.href = URL.createObjectURL(blob);
      link.download = `invoice-${reference}.pdf`;
      link.click();
      URL.revokeObjectURL(link.href);
    } catch (reason) { showError(reason); }
  }

  const roomCards = useMemo(() => rooms.map((room) => (
    (() => {
      const nights = nightsBetween(dates.checkIn, dates.checkOut);
      const stayTotal = nights * Number(room.pricePerNight || 0);
      return (
    <article className="room-card" key={room.id}>
      <div className="room-photo">
        <img src={room.images?.[0]?.imageUrl || "https://images.unsplash.com/photo-1611892440504-42a792e24d32?auto=format&fit=crop&w=1400&q=85"} alt={room.category} />
        <span className="photo-tag">{room.category}</span>
      </div>
      <div className="room-card-body">
        <div className="room-title-row"><h3>{room.category}</h3><span>{money(room.pricePerNight)} <small>/ night</small></span></div>
        <p>{room.description}</p>
        <div className="amenities">{room.amenities?.slice(0, 4).map((item) => <span key={item}>{item}</span>)}</div>
        {nights > 0 && <div className="stay-estimate"><span>{nights} night{nights === 1 ? "" : "s"} · {dates.guests} guest{Number(dates.guests) === 1 ? "" : "s"}</span><strong>{money(stayTotal)} estimated</strong></div>}
        <button className="button button-dark full-button" disabled={busy} onClick={() => bookRoom(room)}>Reserve this room <span>↗</span></button>
      </div>
    </article>
      );
    })()
  )), [rooms, dates, user, busy]);

  return (
    <div className="app-shell">
      <header className="site-header">
        <a className="brand" href="#" onClick={() => setPage("home")} aria-label="Aurelia Hotel home">
          <span className="brand-mark">A</span><span>AURELIA <small>HOTEL & RESIDENCES</small></span>
        </a>
        <button className="mobile-menu-toggle" aria-expanded={mobileNavOpen} aria-label={mobileNavOpen ? "Close navigation" : "Open navigation"}
          onClick={() => setMobileNavOpen(!mobileNavOpen)}>{mobileNavOpen ? "Close" : "Menu"}</button>
        <nav className="desktop-nav">
          <button onClick={() => setPage("home")}>The hotel</button>
          <button onClick={() => setPage("rooms")}>Rooms & suites</button>
          <button onClick={() => user ? setPage("bookings") : setModal("login")}>My stays</button>
          <a href="#experience">Experiences</a>
          <a href="#reviews">Guest stories</a>
          {isAdmin && <button onClick={() => setPage("admin")}>Admin</button>}
          {(isReception || isAdmin) && <button onClick={() => setPage("reception")}>Reception</button>}
        </nav>
        {mobileNavOpen && <nav className="mobile-nav">
          <button onClick={() => { setPage("home"); setMobileNavOpen(false); }}>The hotel</button>
          <button onClick={() => { setPage("rooms"); setMobileNavOpen(false); }}>Rooms & suites</button>
          <button onClick={() => { if (user) setPage("bookings"); else setModal("login"); setMobileNavOpen(false); }}>My stays</button>
          {!user && <>
            <button onClick={() => { setModal("login"); setMobileNavOpen(false); }}>Log in</button>
            <button onClick={() => { setModal("register"); setMobileNavOpen(false); }}>Sign up</button>
          </>}
          {isAdmin && <button onClick={() => { setPage("admin"); setMobileNavOpen(false); }}>Admin</button>}
          {(isReception || isAdmin) && <button onClick={() => { setPage("reception"); setMobileNavOpen(false); }}>Reception</button>}
        </nav>}
        <div className="header-actions">
          {user && <button className="account-link" onClick={openNotifications}>Updates{notifications.some((item) => !item.read) ? " •" : ""}</button>}
          {user ? <button className="account-link" onClick={() => setModal("profile")}>{user.fullName?.split(" ")[0] || "My account"}</button>
            : <button className="account-link" onClick={() => setModal("login")}>Log in</button>}
          {user ? <button className="button button-outline small-button" onClick={logout}>Sign out</button>
            : <button className="button button-dark small-button" onClick={() => setModal("register")}>Sign up</button>}
        </div>
      </header>

      {notice && <div className="toast success-toast" role="status">{notice}<button onClick={() => setNotice("")}>×</button></div>}
      {error && <div className="toast error-toast" role="alert">{error}<button onClick={() => setError("")}>×</button></div>}

      {page === "home" && <>
        <main>
          <section className="hero">
            <div className="hero-image" />
            <div className="hero-content">
              <span className="eyebrow light-eyebrow"><i /> AN ADDRESS ABOVE THE EVERYDAY</span>
              <h1>Find your<br /><em>own</em> kind of quiet.</h1>
              <p>A considered city retreat, where warm hospitality meets a slower, more beautiful pace.</p>
              <a className="hero-link" href="#stay">Discover the Aurelia <span>↘</span></a>
            </div>
            <div className="hero-index"><span>01</span><i /> 03</div>
          </section>

          <section className="booking-panel" id="stay">
            <form onSubmit={searchRooms}>
              <label>ARRIVAL<input type="date" min={tomorrow()} value={dates.checkIn} onChange={(e) => {
                const checkIn = e.target.value;
                const checkOut = dates.checkOut <= checkIn ? tomorrow(2) : dates.checkOut;
                setDates({ ...dates, checkIn, checkOut });
              }} required /></label>
              <label>DEPARTURE<input type="date" min={dates.checkIn || tomorrow()} value={dates.checkOut} onChange={(e) => setDates({ ...dates, checkOut: e.target.value })} required /></label>
              <label>GUESTS<select value={dates.guests} onChange={(e) => setDates({ ...dates, guests: e.target.value })}>{[1, 2, 3, 4, 5, 6].map((n) => <option key={n}>{n}</option>)}</select></label>
              <label>ROOM TYPE<select value={dates.category} onChange={(e) => setDates({ ...dates, category: e.target.value })}>{categories.map(([value, name]) => <option key={value} value={value}>{name}</option>)}</select></label>
              <button className="button button-gold" disabled={busy}>{busy ? "Searching..." : "Find your stay"} <span>↗</span></button>
            </form>
          </section>

          <section className="intro-section section-wrap">
            <div className="intro-copy">
              <span className="eyebrow"><i /> A PLACE TO RETURN TO</span>
              <h2>Considered in every<br />detail. <em>Unhurried</em> by design.</h2>
            </div>
            <p>From the first cup of coffee to the last light over the city, every moment at Aurelia is made to feel entirely your own. Thoughtful spaces, genuine care, and room to simply be.</p>
          </section>

          <section className="rooms-section section-wrap" id="rooms">
            <div className="section-heading">
              <div><span className="eyebrow"><i /> STAY A LITTLE LONGER</span><h2>Rooms with <em>room</em> to breathe.</h2></div>
              <button className="text-link" onClick={() => { searchRooms(); }}>Explore all rooms <span>↗</span></button>
            </div>
            <div className="room-grid">{roomCards.slice(0, 3)}</div>
          </section>

          <section className="experience-section" id="experience">
            <div className="experience-image" />
            <div className="experience-copy">
              <span className="eyebrow light-eyebrow"><i /> THE AURELIA EXPERIENCE</span>
              <h2>The city outside.<br /><em>Your sanctuary within.</em></h2>
              <p>Take the long way around. Let the day find its own rhythm. From a restorative spa ritual to a table set just for you, discover the pleasure of being looked after.</p>
              <button className="hero-link" onClick={() => setNotice("Our concierge would love to help plan your stay.")}>Explore the experience <span>↗</span></button>
            </div>
          </section>

          <section className="reviews-section section-wrap" id="reviews">
            <span className="eyebrow"><i /> NOTES FROM OUR GUESTS</span>
            <h2>Some things are <em>better shared.</em></h2>
            <div className="review-grid">
              {reviews.slice(0, 3).map((review) => <article className="review-card" key={review.id}><div className="stars">{"★".repeat(review.rating)}</div><p>“{review.comment}”</p><div className="review-author">{review.customerName}<small>{review.category}</small></div></article>)}
            </div>
            {!reviews.length && <p className="empty-state">A stay worth talking about. Be among the first guests to share your story after check-out.</p>}
          </section>
        </main>
      </>}

      {page === "rooms" && <main className="inner-page section-wrap">
        <span className="eyebrow"><i /> FIND YOUR SPACE</span><h1 className="page-title">Rooms & <em>suites.</em></h1>
        <form className="room-search-inline" onSubmit={searchRooms}>
          <label>Arrival<input type="date" min={tomorrow()} value={dates.checkIn} onChange={(e) => {
            const checkIn = e.target.value;
            const checkOut = dates.checkOut <= checkIn ? tomorrow(2) : dates.checkOut;
            setDates({ ...dates, checkIn, checkOut });
          }} /></label>
          <label>Departure<input type="date" min={dates.checkIn} value={dates.checkOut} onChange={(e) => setDates({ ...dates, checkOut: e.target.value })} /></label>
          <label>Guests<select value={dates.guests} onChange={(e) => setDates({ ...dates, guests: e.target.value })}>{[1, 2, 3, 4, 5, 6].map((n) => <option key={n}>{n}</option>)}</select></label>
          <label>Room type<select value={dates.category} onChange={(e) => setDates({ ...dates, category: e.target.value })}>{categories.map(([value, name]) => <option key={value} value={value}>{name}</option>)}</select></label>
          <button className="button button-dark" disabled={busy}>{busy ? "Searching..." : "Search dates"}</button>
        </form>
        <div className="room-grid all-rooms-grid">{roomCards}</div>
        {rooms.length === 0 && <div className="empty-state">No rooms match those dates. Try another date or room type.</div>}
      </main>}

      {page === "bookings" && <main className="inner-page section-wrap">
        <span className="eyebrow"><i /> YOUR TIME AT AURELIA</span><h1 className="page-title">Your <em>stays.</em></h1>
        {bookings.length ? <div className="booking-list">{bookings.map((booking) => <article className="booking-row" key={booking.id}>
          <div><span className="eyebrow">{booking.reference}</span><h3>{booking.category} · Room {booking.roomNumber}</h3><p>{booking.checkIn} — {booking.checkOut} · {booking.guestCount} guests</p></div>
          <div className="booking-meta"><strong>{money(booking.totalPrice)}</strong><span className={`status status-${booking.status?.toLowerCase()}`}>{booking.status?.replaceAll("_", " ")}</span></div>
          <div className="booking-actions">{booking.status === "CONFIRMED" && <button className="text-link" onClick={() => downloadInvoice(booking.reference)}>Download invoice ↗</button>}{["PENDING_PAYMENT", "CONFIRMED"].includes(booking.status) && <button className="quiet-button" onClick={() => cancelBooking(booking.reference)}>Cancel</button>}</div>
          {booking.status === "CHECKED_OUT" && <form className="review-form" onSubmit={(event) => submitReview(event, booking.reference)}><label>Share your stay<select name="rating" defaultValue="5">{[5, 4, 3, 2, 1].map((rating) => <option value={rating} key={rating}>{rating} stars</option>)}</select></label><textarea name="comment" maxLength="1200" placeholder="What made your stay memorable?" required /><button className="text-link">Submit review ↗</button></form>}
        </article>)}</div> : <div className="empty-state">You have no reservations yet. <button className="text-link" onClick={() => setPage("rooms")}>Explore rooms ↗</button></div>}
      </main>}

      {page === "admin" && <main className="inner-page section-wrap">
        <span className="eyebrow"><i /> HOTEL OPERATIONS</span><h1 className="page-title">Admin <em>overview.</em></h1>
        <div className="admin-layout">
          <aside className="admin-sidebar">{[["overview", "Overview"], ["rooms", "Rooms"], ["bookings", "Bookings"], ["customers", "Customers"], ["employees", "Employees"], ["payments", "Payments"], ["reports", "Reports"], ["settings", "Settings"]].map(([key, label]) => <button className={adminSection === key ? "active" : ""} key={key} onClick={() => { setAdminSection(key); setRoomDraft(null); }}>{label}<span>›</span></button>)}</aside>
          <div className="admin-content">
        {adminSection === "overview" && (dashboard ? <>
          <div className="stats-grid">{[
            ["Total rooms", dashboard.totalRooms], ["Available rooms", dashboard.availableRooms], ["Occupied rooms", dashboard.occupiedRooms],
            ["Guests", dashboard.totalCustomers], ["Reservations", dashboard.totalReservations], ["Pending", dashboard.pendingReservations],
            ["Today's arrivals", dashboard.todayCheckIns], ["Today's departures", dashboard.todayCheckOuts],
            ["Revenue", money(dashboard.totalRevenue)], ["Occupancy", `${dashboard.occupancyPercentage}%`],
          ].map(([label, value]) => <article className="stat-card" key={label}><span>{label}</span><strong>{value}</strong></article>)}</div>
          <div className="dashboard-lower"><section className="chart-card"><h2>Revenue, last 12 months</h2><div className="revenue-bars">{dashboard.monthlyRevenue?.map((row) => {
            const max = Math.max(1, ...dashboard.monthlyRevenue.map((item) => Number(item.revenue)));
            return <div key={row.month} title={`${row.month}: ${money(row.revenue)}`}><i style={{ height: `${Math.max(4, Number(row.revenue) / max * 100)}%` }} /><span>{row.month.slice(5)}</span></div>;
          })}</div></section><section className="chart-card"><h2>Recent reservations</h2>{dashboard.recentBookings?.slice(0, 5).map((booking) => <div className="mini-booking" key={booking.id}><span>{booking.category}<small>{booking.reference}</small></span><strong>{money(booking.totalPrice)}</strong></div>)}</section></div>
        </> : <div className="loading">Loading hotel metrics...</div>)}
        {adminSection === "rooms" && <section className="chart-card admin-table-wrap"><div className="admin-title-row"><h2>Room inventory</h2><button className="button button-dark" onClick={() => setRoomDraft({})}>Add a room</button></div>
          {roomDraft && <form className="admin-form-grid" onSubmit={saveRoom}>
            <label>Room number<input name="roomNumber" defaultValue={roomDraft.roomNumber || ""} maxLength="16" required /></label>
            <label>Category<select name="categorySlug" defaultValue={roomDraft.categorySlug || roomDraft.category?.toLowerCase().replaceAll(" ", "-") || "standard"}>{categories.filter(([slug]) => slug).map(([slug, name]) => <option value={slug} key={slug}>{name}</option>)}</select></label>
            <label>Description<input name="description" defaultValue={roomDraft.description || ""} maxLength="1500" required /></label>
            <label>Price per night<input name="pricePerNight" type="number" min="0.01" step="0.01" defaultValue={roomDraft.pricePerNight || ""} required /></label>
            <label>Max guests<input name="maxGuests" type="number" min="1" defaultValue={roomDraft.maxGuests || 2} required /></label>
            <label>Status<select name="status" defaultValue={roomDraft.status || "AVAILABLE"}>{["AVAILABLE", "RESERVED", "OCCUPIED", "CLEANING", "MAINTENANCE"].map((item) => <option key={item}>{item}</option>)}</select></label>
            <label>Amenities, comma separated<input name="amenities" defaultValue={roomDraft.amenities?.join(", ") || ""} /></label>
            <label>Image URLs, one per line<textarea name="imageUrls" defaultValue={roomDraft.images?.map((image) => image.imageUrl).join("\n") || ""} /></label>
            <div className="admin-form-actions"><button className="button button-dark">{roomDraft.id ? "Save changes" : "Create room"}</button><button type="button" className="quiet-button" onClick={() => setRoomDraft(null)}>Cancel</button></div>
          </form>}
          <div className="data-table">{adminRooms.map((room) => <div className="data-row" key={room.id}><span><strong>{room.roomNumber}</strong><small>{room.category} · {money(room.pricePerNight)}/night</small></span><span>{room.status}</span><div><button className="text-link" onClick={() => setRoomDraft({ ...room, amenities: room.amenities })}>Edit</button><button className="quiet-button" onClick={() => deleteRoom(room.id)}>Remove</button></div></div>)}</div>
        </section>}
        {adminSection === "bookings" && <section className="chart-card admin-table-wrap"><h2>All reservations</h2><div className="data-table">{bookings.map((booking) => <div className="data-row" key={booking.id}><span><strong>{booking.reference}</strong><small>{booking.category} · {booking.checkIn} — {booking.checkOut}</small></span><span>{booking.status?.replaceAll("_", " ")}</span><strong>{money(booking.totalPrice)}</strong></div>)}</div></section>}
        {adminSection === "customers" && <section className="chart-card admin-table-wrap"><h2>Guest accounts</h2><div className="data-table">{adminCustomers.map((customer) => <div className="data-row" key={customer.id}><span><strong>{customer.fullName}</strong><small>{customer.email}</small></span><span>{customer.phone || "No phone on file"}</span><span>Customer</span></div>)}</div></section>}
        {adminSection === "employees" && <section className="chart-card admin-table-wrap"><h2>Reception team</h2><form className="admin-form-grid" onSubmit={saveEmployee}>
          <label>Full name<input name="fullName" required maxLength="120" /></label><label>Email<input name="email" type="email" required /></label><label>Temporary password<input name="password" type="password" minLength="12" maxLength="72" required /></label><label>Phone<input name="phone" maxLength="32" /></label><label>Employee number<input name="employeeNumber" required maxLength="32" /></label><label>Job title<input name="jobTitle" required maxLength="80" defaultValue="Receptionist" /></label><label>Hire date<input name="hireDate" type="date" required defaultValue={tomorrow(-1)} /></label><div className="admin-form-actions"><button className="button button-dark">Create receptionist</button></div>
        </form><div className="data-table">{adminEmployees.map((employee) => <div className="data-row" key={employee.id}><span><strong>{employee.fullName}</strong><small>{employee.employeeNumber} · {employee.email}</small></span><span>{employee.jobTitle}</span><span>{employee.active ? "Active" : "Inactive"}</span></div>)}</div></section>}
        {adminSection === "payments" && <section className="chart-card admin-table-wrap"><h2>Payments & refunds</h2><div className="data-table">{adminPayments.map((payment) => <div className="data-row" key={payment.id}><span><strong>{payment.transactionReference}</strong><small>{payment.method} · {payment.createdAt?.slice(0, 10)}</small></span><span>{payment.status?.replaceAll("_", " ")}</span><span>{money(payment.amount - payment.refundedAmount)}</span>{payment.status !== "REFUNDED" && <button className="text-link" onClick={() => refundPayment(payment)}>Refund</button>}</div>)}</div></section>}
        {adminSection === "reports" && (dashboard ? <section className="chart-card"><h2>Revenue report · net payments</h2><div className="data-table">{dashboard.monthlyRevenue?.map((row) => <div className="data-row" key={row.month}><span><strong>{row.month}</strong></span><span>{money(row.revenue)}</span></div>)}</div></section> : <div className="loading">Loading report...</div>)}
        {adminSection === "settings" && <section className="chart-card"><h2>System settings</h2><p className="settings-note">Database credentials, signing keys, CORS origins, and administrator bootstrap settings are managed through the deployment environment. Never expose secrets in this dashboard.</p></section>}
          </div>
        </div>
      </main>}

      {page === "reception" && <main className="inner-page section-wrap">
        <span className="eyebrow"><i /> GUEST SERVICES</span><h1 className="page-title">Reception <em>desk.</em></h1>
        <section className="chart-card admin-table-wrap"><h2>Walk-in / front-desk reservation</h2><p className="settings-note">A customer account is created for a new guest email. A room is confirmed only when it is available for the selected dates.</p><form className="admin-form-grid" onSubmit={createWalkIn}>
          <label>Guest name<input name="guestName" required maxLength="120" /></label><label>Guest email<input name="guestEmail" type="email" required maxLength="190" /></label><label>Phone<input name="phone" maxLength="32" /></label>
          <label>Room<select name="roomId" required>{receptionRooms.map((room) => <option value={room.id} key={room.id}>{room.roomNumber} · {room.category} · {money(room.pricePerNight)}/night</option>)}</select></label>
          <label>Check-in<input name="checkIn" type="date" min={tomorrow()} value={dates.checkIn} onChange={(event) => {
            const checkIn = event.target.value;
            setDates({ ...dates, checkIn, checkOut: dates.checkOut <= checkIn ? tomorrow(2) : dates.checkOut });
          }} required /></label><label>Check-out<input name="checkOut" type="date" min={dates.checkIn} value={dates.checkOut} onChange={(event) => setDates({ ...dates, checkOut: event.target.value })} required /></label>
          <label>Guests<input name="guestCount" type="number" min="1" defaultValue="1" required /></label><div className="admin-form-actions"><button className="button button-dark">Confirm front-desk stay</button></div>
        </form></section>
        <div className="booking-list">{bookings.map((booking) => <article className="booking-row" key={booking.id}>
          <div><span className="eyebrow">{booking.reference}</span><h3>{booking.category} · Room {booking.roomNumber}</h3><p>{booking.checkIn} — {booking.checkOut} · {booking.guestCount} guests</p></div>
          <div className="booking-meta"><strong>{booking.status?.replaceAll("_", " ")}</strong><span>{money(booking.totalPrice)}</span></div>
          <div className="booking-actions">{booking.status === "CONFIRMED" && <button className="button button-dark" onClick={() => changeStay(booking.id, "check-in")}>Check in</button>}{booking.status === "CHECKED_IN" && <button className="button button-dark" onClick={() => changeStay(booking.id, "check-out")}>Check out</button>}</div>
        </article>)}</div>
      </main>}

      <footer className="site-footer">
        <div className="footer-top"><a className="brand footer-brand" href="#" onClick={() => setPage("home")}><span className="brand-mark">A</span><span>AURELIA <small>HOTEL & RESIDENCES</small></span></a><p>A softer landing in the heart of the city.</p><a className="text-link" href="mailto:stay@aurelia.example">Get in touch ↗</a></div>
        <div className="footer-bottom"><span>© 2025 Aurelia Hotel. A stay apart.</span><span>Thoughtful hospitality, always.</span><a href="#top">Back to top ↑</a></div>
      </footer>

      {modal && <div className="modal-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget) setModal(""); }}>
        <section className="modal-card" role="dialog" aria-modal="true" aria-labelledby="modal-heading">
          <button className="modal-close" onClick={() => setModal("")} aria-label="Close dialog">×</button>
          {modal === "profile" ? <><span className="eyebrow"><i /> YOUR ACCOUNT</span><h2 id="modal-heading">Welcome, <em>{user?.fullName?.split(" ")[0]}.</em></h2><p>{user?.email}</p><p>Account access: {user?.roles?.join(", ")}</p>{editingProfile ? <form className="auth-form" onSubmit={saveProfile}><label>Full name<input name="fullName" defaultValue={user?.fullName} required maxLength="120" /></label><label>Phone<input name="phone" defaultValue={user?.phone || ""} maxLength="32" /></label><button className="button button-dark full-button">Save profile</button></form> : <button className="text-link" onClick={() => setEditingProfile(true)}>Edit profile</button>}<button className="button button-dark full-button profile-stays" onClick={() => { setModal(""); setPage("bookings"); }}>View my stays</button></> :
            modal === "notifications" ? <><span className="eyebrow"><i /> YOUR STAY, IN THE KNOW</span><h2 id="modal-heading">A few <em>updates.</em></h2>{notifications.length ? <div className="notification-list">{notifications.map((item) => <article className={item.read ? "notification-item read" : "notification-item"} key={item.id}><strong>{item.title}</strong><p>{item.message}</p><small>{new Date(item.createdAt).toLocaleString()}</small>{!item.read && <button className="text-link" onClick={() => markNotificationRead(item.id)}>Mark as read</button>}</article>)}</div> : <p>No updates just yet.</p>}</> :
            modal === "forgot" ? <><span className="eyebrow"><i /> ACCOUNT RECOVERY</span><h2 id="modal-heading">A fresh <em>start.</em></h2><p>Enter your account email and we’ll send a one-time reset link.</p><form className="auth-form" onSubmit={requestPasswordReset}><label>Email address<input name="email" type="email" autoComplete="email" required /></label><button className="button button-dark full-button" disabled={busy}>{busy ? "Sending..." : "Send reset link"} <span>↗</span></button></form></> :
            modal === "reset" ? <><span className="eyebrow"><i /> ACCOUNT RECOVERY</span><h2 id="modal-heading">Choose a new <em>password.</em></h2><form className="auth-form" onSubmit={resetPassword}><PasswordField name="password" label="New password" autoComplete="new-password" minLength={10} maxLength={72} /><PasswordField name="confirmPassword" label="Confirm new password" autoComplete="new-password" minLength={10} maxLength={72} /><button className="button button-dark full-button" disabled={busy}>{busy ? "Saving..." : "Reset password"} <span>↗</span></button></form></> :
            <><span className="eyebrow"><i /> {modal === "register" ? "A MORE PERSONAL STAY" : "WELCOME BACK"}</span><h2 id="modal-heading">{modal === "register" ? <>Make yourself <em>at home.</em></> : <>Good to have you <em>back.</em></>}</h2>
              <form className="auth-form" onSubmit={authenticate}>
                {modal === "register" && <label>Full name<input name="fullName" autoComplete="name" required maxLength="120" /></label>}
                <label>Email address<input name="email" type="email" autoComplete="email" required /></label>
                {modal === "register" && <label>Mobile number<input name="phone" type="tel" autoComplete="tel" pattern="[+()0-9 .-]{7,32}" title="Enter a valid phone number" required maxLength="32" /></label>}
                <PasswordField name="password" label="Password" autoComplete={modal === "register" ? "new-password" : "current-password"} minLength={modal === "register" ? 10 : 1} maxLength={72} />
                {modal === "register" && <PasswordField name="confirmPassword" label="Confirm password" autoComplete="new-password" minLength={10} maxLength={72} />}
                {modal === "login" && <label className="remember-option"><input name="rememberMe" type="checkbox" /> Remember me</label>}
                <button className="button button-dark full-button" disabled={busy}>{busy ? "Please wait..." : modal === "register" ? "Create your account" : "Sign in"} <span>↗</span></button>
              </form>
              <p className="modal-switch">{modal === "register" ? "Already a guest?" : "New to Aurelia?"} <button className="text-link" onClick={() => setModal(modal === "register" ? "login" : "register")}>{modal === "register" ? "Sign in" : "Create an account"}</button>{modal === "login" && <><br /><button className="text-link" onClick={() => setModal("forgot")}>Forgot password?</button></>}</p>
            </>}
        </section>
      </div>}
    </div>
  );
}
