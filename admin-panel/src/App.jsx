import React, { useEffect, useState } from "react";
import {
  collection,
  doc,
  onSnapshot,
  orderBy,
  query,
  updateDoc,
  where,
} from "firebase/firestore";
import { db } from "./firebase";
import {
  CheckCircle2,
  Droplets,
  Package,
  ShoppingBag,
  Users,
  Wrench,
  XCircle,
} from "lucide-react";

const ORDER_STATUSES = ["Placed", "Confirmed", "Shipped", "Delivered", "Cancelled"];
const SERVICE_STATUSES = ["Open", "Assigned", "Completed"];

const STATUS_COLORS = {
  Placed: "bg-blue-50 text-blue-700 border-blue-200",
  Confirmed: "bg-indigo-50 text-indigo-700 border-indigo-200",
  Shipped: "bg-amber-50 text-amber-700 border-amber-200",
  Delivered: "bg-emerald-50 text-emerald-700 border-emerald-200",
  Cancelled: "bg-rose-50 text-rose-700 border-rose-200",
  Open: "bg-amber-50 text-amber-700 border-amber-200",
  Assigned: "bg-blue-50 text-blue-700 border-blue-200",
  Completed: "bg-emerald-50 text-emerald-700 border-emerald-200",
  pending: "bg-amber-50 text-amber-700 border-amber-200",
  approved: "bg-emerald-50 text-emerald-700 border-emerald-200",
  rejected: "bg-rose-50 text-rose-700 border-rose-200",
};

function formatCurrency(amount) {
  return new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 0,
  }).format(amount || 0);
}

function formatDate(ts) {
  if (!ts) return "Just now";
  const d = ts.toDate ? ts.toDate() : new Date(ts);
  return d.toLocaleString("en-IN", {
    day: "2-digit",
    month: "short",
    hour: "2-digit",
    minute: "2-digit",
  });
}

export default function App() {
  const [tab, setTab] = useState("orders");
  const [orders, setOrders] = useState([]);
  const [dealers, setDealers] = useState([]);
  const [bookings, setBookings] = useState([]);
  const [products, setProducts] = useState([]);
  const [updatingId, setUpdatingId] = useState(null);

  useEffect(() => {
    const unsubOrders = onSnapshot(
      query(collection(db, "orders"), orderBy("createdAt", "desc")),
      (snap) => setOrders(snap.docs.map((d) => ({ id: d.id, ...d.data() }))),
      (err) => console.error("Orders listener error:", err)
    );

    const unsubDealers = onSnapshot(
      query(collection(db, "users"), where("role", "==", "dealer")),
      (snap) => setDealers(snap.docs.map((d) => ({ id: d.id, ...d.data() }))),
      (err) => console.error("Dealers listener error:", err)
    );

    const unsubBookings = onSnapshot(
      query(collection(db, "service_bookings"), orderBy("createdAt", "desc")),
      (snap) => setBookings(snap.docs.map((d) => ({ id: d.id, ...d.data() }))),
      (err) => console.error("Bookings listener error:", err)
    );

    const unsubProducts = onSnapshot(
      collection(db, "products"),
      (snap) => setProducts(snap.docs.map((d) => ({ id: d.id, ...d.data() }))),
      (err) => console.error("Products listener error:", err)
    );

    return () => {
      unsubOrders();
      unsubDealers();
      unsubBookings();
      unsubProducts();
    };
  }, []);

  async function updateOrderStatus(orderId, orderStatus) {
    setUpdatingId(orderId);
    try {
      await updateDoc(doc(db, "orders", orderId), { orderStatus });
    } finally {
      setUpdatingId(null);
    }
  }

  async function updateDealerStatus(userId, dealerStatus) {
    setUpdatingId(userId);
    try {
      await updateDoc(doc(db, "users", userId), { dealerStatus });
    } finally {
      setUpdatingId(null);
    }
  }

  async function updateBookingStatus(bookingId, status) {
    setUpdatingId(bookingId);
    try {
      await updateDoc(doc(db, "service_bookings", bookingId), { status });
    } finally {
      setUpdatingId(null);
    }
  }

  const totalRevenue = orders
    .filter((o) => o.orderStatus !== "Cancelled")
    .reduce((sum, o) => sum + (Number(o.totalAmount) || 0), 0);
  const pendingDealersCount = dealers.filter((d) => d.dealerStatus === "pending").length;
  const openBookingsCount = bookings.filter((b) => b.status === "Open").length;

  return (
    <div className="min-h-screen bg-slate-50">
      <header className="sticky top-0 z-20 border-b border-slate-200 bg-white/95 backdrop-blur">
        <div className="mx-auto flex max-w-7xl items-center justify-between px-4 py-3.5 sm:px-6">
          <div className="flex items-center gap-2.5">
            <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-sky-600 text-white shadow-sm">
              <Droplets className="h-5 w-5" />
            </div>
            <div>
              <h1 className="text-base font-bold text-slate-900">AquaPure Admin</h1>
              <p className="text-xs text-slate-500">Live Firestore Sync · water-purifier-da686</p>
            </div>
          </div>
          <span className="inline-flex items-center gap-1.5 rounded-full border border-emerald-200 bg-emerald-50 px-3 py-1 text-xs font-medium text-emerald-700">
            <span className="h-2 w-2 animate-pulse rounded-full bg-emerald-500" />
            Real-time Connected
          </span>
        </div>
      </header>

      <main className="mx-auto max-w-7xl px-4 py-6 sm:px-6">
        <div className="mb-6 grid grid-cols-2 gap-4 lg:grid-cols-4">
          <StatCard label="Total Orders" value={orders.length} sub={formatCurrency(totalRevenue)} />
          <StatCard label="Pending Dealers" value={pendingDealersCount} sub={`${dealers.length} total dealers`} />
          <StatCard label="Open Service Requests" value={openBookingsCount} sub={`${bookings.length} total bookings`} />
          <StatCard label="Catalog Products" value={products.length} sub="5 categories active" />
        </div>

        <div className="mb-6 flex flex-wrap gap-2 border-b border-slate-200 pb-3">
          <TabButton active={tab === "orders"} onClick={() => setTab("orders")} icon={<ShoppingBag className="h-4 w-4" />} label={`Orders (${orders.length})`} />
          <TabButton active={tab === "dealers"} onClick={() => setTab("dealers")} icon={<Users className="h-4 w-4" />} label={`Dealers (${dealers.length})`} badge={pendingDealersCount} />
          <TabButton active={tab === "service"} onClick={() => setTab("service")} icon={<Wrench className="h-4 w-4" />} label={`Service Desk (${bookings.length})`} badge={openBookingsCount} />
          <TabButton active={tab === "products"} onClick={() => setTab("products")} icon={<Package className="h-4 w-4" />} label={`Catalog (${products.length})`} />
        </div>

        {tab === "orders" && (
          <div className="space-y-3">
            {orders.length === 0 ? (
              <EmptyState text="No orders yet. Place an order in the Android app to see it appear here live." />
            ) : (
              orders.map((order) => (
                <div key={order.id} className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
                  <div className="flex flex-wrap items-start justify-between gap-4">
                    <div>
                      <div className="flex flex-wrap items-center gap-2">
                        <span className="font-mono text-sm font-semibold text-slate-900">#{order.orderId || order.id.slice(0, 8)}</span>
                        <span className={`rounded-full border px-2.5 py-0.5 text-xs font-medium ${order.userRole === "dealer" ? "border-purple-200 bg-purple-50 text-purple-700" : "border-slate-200 bg-slate-100 text-slate-700"}`}>
                          {order.userRole === "dealer" ? "Dealer Bulk" : "Customer"}
                        </span>
                        <span className={`rounded-full border px-2.5 py-0.5 text-xs font-medium ${STATUS_COLORS[order.orderStatus] || "bg-slate-100 text-slate-700"}`}>
                          {order.orderStatus || "Placed"}
                        </span>
                      </div>
                      <p className="mt-1 text-sm text-slate-700">
                        <span className="font-medium">{order.userName || "Unknown"}</span> · {order.userPhone || "No phone"} · {formatDate(order.createdAt)}
                      </p>
                      <p className="mt-0.5 text-xs text-slate-500">{order.deliveryAddress || "No address provided"}</p>
                      {order.paymentId && (
                        <p className="mt-1 font-mono text-xs text-emerald-700">Razorpay: {order.paymentId}</p>
                      )}
                    </div>

                    <div className="flex items-center gap-3">
                      <div className="text-right">
                        <p className="text-lg font-bold text-slate-900">{formatCurrency(order.totalAmount)}</p>
                        <p className="text-xs text-slate-500">{order.items?.length || 0} item(s)</p>
                      </div>
                      <select
                        disabled={updatingId === order.id}
                        value={order.orderStatus || "Placed"}
                        onChange={(e) => updateOrderStatus(order.id, e.target.value)}
                        className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-sm font-medium text-slate-700 focus:border-sky-500 focus:outline-none"
                      >
                        {ORDER_STATUSES.map((s) => (
                          <option key={s} value={s}>{s}</option>
                        ))}
                      </select>
                    </div>
                  </div>

                  {order.items && order.items.length > 0 && (
                    <div className="mt-3 border-t border-slate-100 pt-3">
                      <div className="flex flex-wrap gap-2">
                        {order.items.map((item, idx) => (
                          <span key={idx} className="rounded-lg bg-slate-50 px-2.5 py-1 text-xs text-slate-700">
                            {item.qty}× {item.name} ({formatCurrency(item.unitPrice)})
                          </span>
                        ))}
                      </div>
                    </div>
                  )}
                </div>
              ))
            )}
          </div>
        )}

        {tab === "dealers" && (
          <div className="space-y-3">
            {dealers.length === 0 ? (
              <EmptyState text="No dealer accounts registered yet." />
            ) : (
              dealers.map((dealer) => (
                <div key={dealer.id} className="flex flex-wrap items-center justify-between gap-4 rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
                  <div>
                    <div className="flex items-center gap-2">
                      <h3 className="font-semibold text-slate-900">{dealer.businessName || dealer.name || "Unnamed Dealer"}</h3>
                      <span className={`rounded-full border px-2.5 py-0.5 text-xs font-medium capitalize ${STATUS_COLORS[dealer.dealerStatus] || "bg-slate-100 text-slate-700"}`}>
                        {dealer.dealerStatus || "pending"}
                      </span>
                    </div>
                    <p className="mt-1 text-sm text-slate-600">
                      {dealer.name} · {dealer.email} · {dealer.phone || "No phone"}
                    </p>
                    {dealer.address && <p className="mt-0.5 text-xs text-slate-500">{dealer.address}</p>}
                  </div>
                  <div className="flex items-center gap-2">
                    <button
                      disabled={updatingId === dealer.id || dealer.dealerStatus === "approved"}
                      onClick={() => updateDealerStatus(dealer.id, "approved")}
                      className="inline-flex items-center gap-1.5 rounded-lg bg-emerald-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-emerald-700 disabled:opacity-40"
                    >
                      <CheckCircle2 className="h-4 w-4" /> Approve
                    </button>
                    <button
                      disabled={updatingId === dealer.id || dealer.dealerStatus === "rejected"}
                      onClick={() => updateDealerStatus(dealer.id, "rejected")}
                      className="inline-flex items-center gap-1.5 rounded-lg border border-rose-200 bg-rose-50 px-3 py-1.5 text-xs font-semibold text-rose-700 hover:bg-rose-100 disabled:opacity-40"
                    >
                      <XCircle className="h-4 w-4" /> Reject
                    </button>
                  </div>
                </div>
              ))
            )}
          </div>
        )}

        {tab === "service" && (
          <div className="space-y-3">
            {bookings.length === 0 ? (
              <EmptyState text="No service bookings yet." />
            ) : (
              bookings.map((b) => (
                <div key={b.id} className="flex flex-wrap items-center justify-between gap-4 rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="font-semibold text-slate-900">{b.serviceType || "Service"}</span>
                      <span className={`rounded-full border px-2.5 py-0.5 text-xs font-medium ${STATUS_COLORS[b.status] || "bg-slate-100 text-slate-700"}`}>
                        {b.status || "Open"}
                      </span>
                    </div>
                    <p className="mt-1 text-sm text-slate-700">
                      {b.userName} · {b.phone} · Model: <span className="font-medium">{b.purifierModel || "N/A"}</span>
                    </p>
                    <p className="mt-0.5 text-xs text-slate-500">
                      Preferred: {b.preferredDate || "Anytime"} · {b.address || "No address"}
                    </p>
                  </div>
                  <select
                    disabled={updatingId === b.id}
                    value={b.status || "Open"}
                    onChange={(e) => updateBookingStatus(b.id, e.target.value)}
                    className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-sm font-medium text-slate-700 focus:border-sky-500 focus:outline-none"
                  >
                    {SERVICE_STATUSES.map((s) => (
                      <option key={s} value={s}>{s}</option>
                    ))}
                  </select>
                </div>
              ))
            )}
          </div>
        )}

        {tab === "products" && (
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
            {products.map((p) => (
              <div key={p.id} className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
                <div className="flex h-40 items-center justify-center bg-slate-100 p-3">
                  <img src={p.imageUrl} alt={p.name} className="max-h-full max-w-full object-contain" />
                </div>
                <div className="p-3.5">
                  <span className="text-[11px] font-semibold uppercase tracking-wide text-sky-600">{p.category}</span>
                  <h3 className="mt-0.5 line-clamp-1 text-sm font-semibold text-slate-900">{p.name}</h3>
                  <div className="mt-2 flex items-baseline justify-between text-xs">
                    <span className="font-bold text-slate-900">Retail: {formatCurrency(p.retailPrice)}</span>
                    <span className="font-medium text-purple-700">Dealer: {formatCurrency(p.wholesalePrice)}</span>
                  </div>
                </div>
              </div>
            ))}
          </div>
        )}
      </main>
    </div>
  );
}

function StatCard({ label, value, sub }) {
  return (
    <div className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
      <p className="text-xs font-medium text-slate-500">{label}</p>
      <p className="mt-1 text-2xl font-bold text-slate-900">{value}</p>
      <p className="mt-0.5 text-xs text-slate-500">{sub}</p>
    </div>
  );
}

function TabButton({ active, onClick, icon, label, badge }) {
  return (
    <button
      onClick={onClick}
      className={`inline-flex items-center gap-2 rounded-lg px-3.5 py-2 text-sm font-medium transition ${
        active
          ? "bg-sky-600 text-white shadow-sm"
          : "bg-white text-slate-600 hover:bg-slate-100 border border-slate-200"
      }`}
    >
      {icon}
      <span>{label}</span>
      {badge > 0 && (
        <span className={`rounded-full px-1.5 py-0.5 text-[10px] font-bold ${active ? "bg-white text-sky-700" : "bg-amber-100 text-amber-800"}`}>
          {badge}
        </span>
      )}
    </button>
  );
}

function EmptyState({ text }) {
  return (
    <div className="rounded-xl border border-dashed border-slate-300 bg-white p-10 text-center text-sm text-slate-500">
      {text}
    </div>
  );
}
