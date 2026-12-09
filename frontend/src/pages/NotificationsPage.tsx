import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { Bell, CheckCheck, Mail, MessageSquare, Smartphone, Sliders } from "lucide-react";
import { api, AppNotificationRecord, NotificationPreferences } from "../lib/api";
import { useAuth } from "../lib/auth";

export function NotificationsPage() {
  const { user } = useAuth();
  const [notifications, setNotifications] = useState<AppNotificationRecord[]>([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const [prefs, setPrefs] = useState<NotificationPreferences | null>(null);
  const [savingPrefs, setSavingPrefs] = useState(false);
  const [statusMessage, setStatusMessage] = useState<string | null>(null);

  const load = () => {
    if (!user) return;
    api
      .getMyNotifications("IN_APP")
      .then((res) => {
        setNotifications(res.notifications);
        setUnreadCount(res.unreadCount);
      })
      .catch(() => setNotifications([]));
    api.getNotificationPreferences().then(setPrefs).catch(() => setPrefs(null));
  };

  useEffect(() => {
    load();
  }, [user]);

  const handleMarkRead = async (id: string) => {
    await api.markNotificationRead(id);
    load();
  };

  const handleMarkAllRead = async () => {
    await api.markAllNotificationsRead();
    setStatusMessage("All notifications marked as read.");
    load();
  };

  const handleTogglePref = async (
    key: "emailEnabled" | "smsEnabled" | "whatsappEnabled" | "pushEnabled"
  ) => {
    if (!prefs) return;
    setSavingPrefs(true);
    setStatusMessage(null);
    const updated = {
      emailEnabled: prefs.emailEnabled,
      smsEnabled: prefs.smsEnabled,
      whatsappEnabled: prefs.whatsappEnabled,
      pushEnabled: prefs.pushEnabled,
      [key]: !prefs[key],
    };
    try {
      const saved = await api.updateNotificationPreferences(updated);
      setPrefs(saved);
      setStatusMessage("Notification channel preferences saved.");
    } finally {
      setSavingPrefs(false);
    }
  };

  if (!user) {
    return (
      <div className="mx-auto max-w-2xl px-4 py-16 text-center">
        <Bell className="mx-auto h-12 w-12 text-primary" />
        <h1 className="mt-4 text-2xl font-bold text-slate-900">Notifications &amp; Alerts</h1>
        <p className="mt-2 text-sm text-slate-600">
          Sign in to view your booking updates, Trust Passport milestones, Safety Centre alerts,
          and multi-channel preferences.
        </p>
        <Link
          to="/auth"
          className="mt-6 inline-block rounded-xl bg-primary px-6 py-3 text-sm font-semibold text-white"
        >
          Sign in
        </Link>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-6xl px-4 py-8 sm:px-6 lg:px-8">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-slate-900 sm:text-3xl">
            Notifications &amp; Preferences
          </h1>
          <p className="mt-1 text-sm text-slate-600">
            Stay updated across in-app alerts, Email, SMS, WhatsApp, and Push channels.
          </p>
        </div>
        {unreadCount > 0 && (
          <button
            onClick={handleMarkAllRead}
            className="inline-flex w-fit items-center gap-1.5 rounded-xl border border-slate-200 bg-white px-4 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50"
          >
            <CheckCheck className="h-4 w-4 text-primary" /> Mark all {unreadCount} read
          </button>
        )}
      </div>

      {statusMessage && (
        <div className="mt-4 rounded-xl border border-teal-200 bg-teal-50 p-3 text-xs font-medium text-teal-900">
          {statusMessage}
        </div>
      )}

      <div className="mt-6 grid grid-cols-1 gap-6 lg:grid-cols-3">
        {/* Inbox */}
        <div className="space-y-3 lg:col-span-2">
          <h2 className="text-base font-bold text-slate-900">
            Inbox ({unreadCount} unread)
          </h2>
          {notifications.length === 0 ? (
            <div className="rounded-2xl border border-dashed border-slate-300 p-8 text-center text-sm text-slate-500">
              No notifications yet. Activity from bookings, payments, extensions, and Safety Centre
              cases will appear here.
            </div>
          ) : (
            notifications.map((n) => {
              const unread = n.deliveryStatus !== "READ";
              return (
                <div
                  key={n.id}
                  className={`rounded-2xl border p-4 transition ${
                    unread
                      ? "border-primary/40 bg-primary/5"
                      : "border-slate-200 bg-white"
                  }`}
                >
                  <div className="flex items-start justify-between gap-3">
                    <div>
                      <div className="flex items-center gap-2">
                        {unread && (
                          <span className="h-2 w-2 rounded-full bg-primary" aria-label="Unread" />
                        )}
                        <h3 className="text-sm font-bold text-slate-900">{n.title}</h3>
                      </div>
                      <p className="mt-1 text-xs leading-relaxed text-slate-600">{n.body}</p>
                      <p className="mt-2 text-[11px] text-slate-400">
                        {n.eventType.replaceAll("_", " ")} •{" "}
                        {new Date(n.createdAt).toLocaleString("en-ZA")}
                      </p>
                    </div>
                    {unread && (
                      <button
                        onClick={() => handleMarkRead(n.id)}
                        className="shrink-0 rounded-lg border border-slate-200 bg-white px-2.5 py-1 text-xs font-semibold text-slate-700 hover:bg-slate-50"
                      >
                        Mark read
                      </button>
                    )}
                  </div>
                </div>
              );
            })
          )}
        </div>

        {/* Channel Preferences */}
        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm h-fit">
          <div className="flex items-center gap-2">
            <Sliders className="h-4 w-4 text-primary" />
            <h2 className="text-base font-bold text-slate-900">Delivery Channels</h2>
          </div>
          <p className="mt-1 text-xs text-slate-500">
            In-app alerts are always active. Choose which additional channels receive real-time
            updates.
          </p>

          {prefs && (
            <div className="mt-4 space-y-3">
              {[
                {
                  key: "emailEnabled" as const,
                  label: "Email Alerts",
                  desc: "Booking confirmations, receipts & agreements",
                  icon: Mail,
                },
                {
                  key: "smsEnabled" as const,
                  label: "SMS (South Africa)",
                  desc: "Time-sensitive booking holds & OTPs",
                  icon: Smartphone,
                },
                {
                  key: "whatsappEnabled" as const,
                  label: "WhatsApp Updates",
                  desc: "Check-in reminders & landlord messages",
                  icon: MessageSquare,
                },
                {
                  key: "pushEnabled" as const,
                  label: "Push Notifications",
                  desc: "Instant alerts on web & mobile devices",
                  icon: Bell,
                },
              ].map((ch) => {
                const Icon = ch.icon;
                const enabled = prefs[ch.key];
                return (
                  <button
                    key={ch.key}
                    type="button"
                    disabled={savingPrefs}
                    onClick={() => handleTogglePref(ch.key)}
                    className="flex w-full items-center justify-between rounded-xl border border-slate-200 p-3 text-left hover:bg-slate-50 disabled:opacity-60"
                  >
                    <div className="flex items-start gap-2.5 pr-3">
                      <Icon className="mt-0.5 h-4 w-4 shrink-0 text-primary" />
                      <div>
                        <p className="text-xs font-bold text-slate-900">{ch.label}</p>
                        <p className="text-[11px] text-slate-500">{ch.desc}</p>
                      </div>
                    </div>
                    <span
                      className={`shrink-0 rounded-full px-2.5 py-0.5 text-[11px] font-bold ${
                        enabled
                          ? "bg-emerald-100 text-emerald-800"
                          : "bg-slate-100 text-slate-500"
                      }`}
                    >
                      {enabled ? "ON" : "OFF"}
                    </span>
                  </button>
                );
              })}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
