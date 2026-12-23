import { FormEvent, useCallback, useEffect, useState } from "react";
import {
  Account,
  AccountType,
  AuthResponse,
  Category,
  Currency,
  PageResponse,
  SummaryResponse,
  Transaction,
  TransactionType,
  apiRequest,
  authApi,
  loadSession,
  saveSession,
} from "./api";

type Tab = "dashboard" | "accounts" | "transactions" | "goals";

const currentMonth = () => new Date().toISOString().slice(0, 7);
const todayIso = () => new Date().toISOString().slice(0, 10);

const formatMoney = (value: number, currency: Currency = "BRL") =>
  new Intl.NumberFormat(currency === "USD" ? "en-US" : "pt-BR", {
    style: "currency",
    currency,
  }).format(value);

export default function App() {
  const [session, setSession] = useState<AuthResponse | null>(() => loadSession());
  const [authMode, setAuthMode] = useState<"login" | "register">("login");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [fullName, setFullName] = useState("");

  const [tab, setTab] = useState<Tab>("dashboard");
  const [month, setMonth] = useState(currentMonth());
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const [summary, setSummary] = useState<SummaryResponse | null>(null);
  const [accounts, setAccounts] = useState<Account[]>([]);
  const [categories, setCategories] = useState<Category[]>([]);
  const [txPage, setTxPage] = useState<PageResponse<Transaction>>({
    content: [],
    page: 0,
    size: 10,
    totalElements: 0,
    totalPages: 0,
  });

  const [accName, setAccName] = useState("");
  const [accType, setAccType] = useState<AccountType>("CHECKING");
  const [accCurrency, setAccCurrency] = useState<Currency>("BRL");
  const [accBalance, setAccBalance] = useState("0");

  const [txAccountId, setTxAccountId] = useState("");
  const [txCategoryId, setTxCategoryId] = useState("");
  const [txType, setTxType] = useState<TransactionType>("EXPENSE");
  const [txAmount, setTxAmount] = useState("");
  const [txDesc, setTxDesc] = useState("");
  const [txDate, setTxDate] = useState(todayIso());
  const [filterType, setFilterType] = useState<"" | TransactionType>("");

  const [goalCategoryId, setGoalCategoryId] = useState("");
  const [goalLimit, setGoalLimit] = useState("");

  const refreshData = useCallback(
    async (activeSession: AuthResponse, selectedMonth: string, typeFilter: "" | TransactionType) => {
      try {
        setError(null);
        const query = typeFilter ? `?type=${typeFilter}&size=20` : "?size=20";
        const [sumRes, accRes, catRes, txRes] = await Promise.all([
          apiRequest<SummaryResponse>(`/api/v1/summary?month=${selectedMonth}`, {}, activeSession, setSession),
          apiRequest<Account[]>("/api/v1/accounts", {}, activeSession, setSession),
          apiRequest<Category[]>("/api/v1/categories", {}, activeSession, setSession),
          apiRequest<PageResponse<Transaction>>(`/api/v1/transactions${query}`, {}, activeSession, setSession),
        ]);
        setSummary(sumRes);
        setAccounts(accRes);
        setCategories(catRes);
        setTxPage(txRes);
        if (!txAccountId && accRes[0]) setTxAccountId(accRes[0].id);
        if (!txCategoryId && catRes[0]) setTxCategoryId(catRes[0].id);
        if (!goalCategoryId && catRes[0]) setGoalCategoryId(catRes[0].id);
      } catch (err) {
        setError(err instanceof Error ? err.message : "Failed to load data");
      }
    },
    [txAccountId, txCategoryId, goalCategoryId],
  );

  useEffect(() => {
    if (session) {
      void refreshData(session, month, filterType);
    }
  }, [session, month, filterType, refreshData]);

  async function handleAuth(e: FormEvent) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      const next =
        authMode === "login"
          ? await authApi.login(email, password)
          : await authApi.register(email, password, fullName);
      saveSession(next);
      setSession(next);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Authentication failed");
    } finally {
      setBusy(false);
    }
  }

  async function handleLogout() {
    if (!session) return;
    try {
      await authApi.logout(session.refreshToken);
    } catch {
      // clear local session regardless
    }
    saveSession(null);
    setSession(null);
  }

  async function handleCreateAccount(e: FormEvent) {
    e.preventDefault();
    if (!session) return;
    try {
      await apiRequest(
        "/api/v1/accounts",
        {
          method: "POST",
          body: JSON.stringify({
            name: accName,
            type: accType,
            currency: accCurrency,
            openingBalance: Number(accBalance || 0),
          }),
        },
        session,
        setSession,
      );
      setAccName("");
      setAccBalance("0");
      await refreshData(session, month, filterType);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Could not create account");
    }
  }

  async function handleCreateTransaction(e: FormEvent) {
    e.preventDefault();
    if (!session) return;
    try {
      await apiRequest(
        "/api/v1/transactions",
        {
          method: "POST",
          body: JSON.stringify({
            accountId: txAccountId,
            categoryId: txCategoryId,
            type: txType,
            amount: Number(txAmount),
            description: txDesc,
            occurredOn: txDate,
          }),
        },
        session,
        setSession,
      );
      setTxAmount("");
      setTxDesc("");
      await refreshData(session, month, filterType);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Could not create transaction");
    }
  }

  async function handleDeleteTransaction(id: string) {
    if (!session) return;
    try {
      await apiRequest(`/api/v1/transactions/${id}`, { method: "DELETE" }, session, setSession);
      await refreshData(session, month, filterType);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Could not delete transaction");
    }
  }

  async function handleUpsertGoal(e: FormEvent) {
    e.preventDefault();
    if (!session) return;
    try {
      await apiRequest(
        "/api/v1/goals",
        {
          method: "PUT",
          body: JSON.stringify({
            categoryId: goalCategoryId,
            month,
            limitAmount: Number(goalLimit),
          }),
        },
        session,
        setSession,
      );
      setGoalLimit("");
      await refreshData(session, month, filterType);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Could not save goal");
    }
  }

  if (!session) {
    return (
      <main className="min-h-screen flex items-center justify-center p-4 bg-slate-950">
        <div className="w-full max-w-md rounded-2xl bg-slate-900 border border-slate-800 p-6 shadow-xl">
          <div className="mb-6">
            <span className="text-xs font-semibold uppercase tracking-widest text-violet-400">
              Kotlin Expense API · PWA
            </span>
            <h1 className="text-2xl font-bold mt-1">
              {authMode === "login" ? "Sign in to your account" : "Create your account"}
            </h1>
          </div>
          {error && (
            <div className="mb-4 rounded-lg bg-rose-950/70 border border-rose-700 px-3 py-2 text-sm text-rose-200">
              {error}
            </div>
          )}
          <form onSubmit={handleAuth} className="space-y-4">
            {authMode === "register" && (
              <input
                type="text"
                required
                placeholder="Full name"
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
                className="w-full rounded-lg bg-slate-950 border border-slate-700 px-3 py-2 text-sm focus:border-violet-500 outline-none"
              />
            )}
            <input
              type="email"
              required
              placeholder="Email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              className="w-full rounded-lg bg-slate-950 border border-slate-700 px-3 py-2 text-sm focus:border-violet-500 outline-none"
            />
            <input
              type="password"
              required
              minLength={8}
              placeholder="Password (min 8 chars)"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              className="w-full rounded-lg bg-slate-950 border border-slate-700 px-3 py-2 text-sm focus:border-violet-500 outline-none"
            />
            <button
              type="submit"
              disabled={busy}
              className="w-full rounded-lg bg-violet-600 hover:bg-violet-500 disabled:opacity-50 py-2.5 text-sm font-semibold transition"
            >
              {busy ? "Please wait..." : authMode === "login" ? "Sign in" : "Register"}
            </button>
          </form>
          <button
            type="button"
            onClick={() => {
              setAuthMode(authMode === "login" ? "register" : "login");
              setError(null);
            }}
            className="mt-4 w-full text-center text-xs text-slate-400 hover:text-slate-200"
          >
            {authMode === "login" ? "Need an account? Register" : "Already have an account? Sign in"}
          </button>
        </div>
      </main>
    );
  }

  return (
    <div className="min-h-screen bg-slate-950 text-slate-100">
      <header className="border-b border-slate-800 bg-slate-900/80 backdrop-blur sticky top-0 z-10">
        <div className="max-w-5xl mx-auto px-4 py-3 flex items-center justify-between gap-4">
          <div>
            <h1 className="text-lg font-bold text-white">Expense Tracker PWA</h1>
            <p className="text-xs text-slate-400">{session.user.fullName} · {session.user.email}</p>
          </div>
          <div className="flex items-center gap-3">
            <input
              type="month"
              value={month}
              onChange={(e) => setMonth(e.target.value)}
              className="rounded-lg bg-slate-950 border border-slate-700 px-2.5 py-1.5 text-xs"
            />
            <button
              type="button"
              onClick={handleLogout}
              className="rounded-lg border border-slate-700 hover:border-rose-500 px-3 py-1.5 text-xs"
            >
              Logout
            </button>
          </div>
        </div>
        <nav className="max-w-5xl mx-auto px-4 flex gap-2 overflow-x-auto pb-2">
          {(["dashboard", "accounts", "transactions", "goals"] as Tab[]).map((item) => (
            <button
              key={item}
              type="button"
              onClick={() => setTab(item)}
              className={`px-3 py-1.5 rounded-lg text-xs font-medium capitalize transition ${
                tab === item ? "bg-violet-600 text-white" : "text-slate-400 hover:bg-slate-800"
              }`}
            >
              {item}
            </button>
          ))}
        </nav>
      </header>

      <main className="max-w-5xl mx-auto px-4 py-6 space-y-6">
        {error && (
          <div className="rounded-lg bg-rose-950/70 border border-rose-700 px-4 py-2.5 text-sm text-rose-200">
            {error}
          </div>
        )}

        {tab === "dashboard" && summary && (
          <section className="space-y-6">
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
              <div className="rounded-xl bg-slate-900 border border-slate-800 p-4">
                <p className="text-xs text-slate-400">Income ({summary.month})</p>
                <p className="text-2xl font-bold text-emerald-400 mt-1">{formatMoney(summary.totalIncome)}</p>
              </div>
              <div className="rounded-xl bg-slate-900 border border-slate-800 p-4">
                <p className="text-xs text-slate-400">Expenses ({summary.month})</p>
                <p className="text-2xl font-bold text-rose-400 mt-1">{formatMoney(summary.totalExpenses)}</p>
              </div>
              <div className="rounded-xl bg-slate-900 border border-slate-800 p-4">
                <p className="text-xs text-slate-400">Net Cash Flow</p>
                <p className="text-2xl font-bold text-white mt-1">{formatMoney(summary.netCashFlow)}</p>
              </div>
            </div>

            <div className="rounded-xl bg-slate-900 border border-slate-800 p-4">
              <h2 className="text-sm font-semibold mb-3">Monthly Goals Progress</h2>
              {summary.goals.length === 0 ? (
                <p className="text-xs text-slate-400">No goals configured for {summary.month}.</p>
              ) : (
                <div className="space-y-3">
                  {summary.goals.map((g) => (
                    <div key={g.categoryId}>
                      <div className="flex justify-between text-xs mb-1">
                        <span>{g.categoryName}</span>
                        <span className={g.exceeded ? "text-rose-400 font-semibold" : "text-slate-300"}>
                          {formatMoney(g.spent)} / {formatMoney(g.limit)} ({g.percentUsed}%)
                        </span>
                      </div>
                      <div className="h-2 rounded-full bg-slate-800 overflow-hidden">
                        <div
                          className={`h-full ${g.exceeded ? "bg-rose-500" : "bg-violet-500"}`}
                          style={{ width: `${Math.min(100, Math.max(0, g.percentUsed))}%` }}
                        />
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </section>
        )}

        {tab === "accounts" && (
          <section className="space-y-4">
            <form onSubmit={handleCreateAccount} className="rounded-xl bg-slate-900 border border-slate-800 p-4 grid grid-cols-1 sm:grid-cols-5 gap-3">
              <input
                required
                placeholder="Account name"
                value={accName}
                onChange={(e) => setAccName(e.target.value)}
                className="rounded-lg bg-slate-950 border border-slate-700 px-3 py-2 text-sm"
              />
              <select value={accType} onChange={(e) => setAccType(e.target.value as AccountType)} className="rounded-lg bg-slate-950 border border-slate-700 px-3 py-2 text-sm">
                <option value="CHECKING">Checking</option>
                <option value="SAVINGS">Savings</option>
                <option value="CREDIT_CARD">Credit Card</option>
                <option value="CASH">Cash</option>
              </select>
              <select value={accCurrency} onChange={(e) => setAccCurrency(e.target.value as Currency)} className="rounded-lg bg-slate-950 border border-slate-700 px-3 py-2 text-sm">
                <option value="BRL">BRL</option>
                <option value="EUR">EUR</option>
                <option value="GBP">GBP</option>
                <option value="USD">USD</option>
              </select>
              <input
                type="number"
                step="0.01"
                placeholder="Opening balance"
                value={accBalance}
                onChange={(e) => setAccBalance(e.target.value)}
                className="rounded-lg bg-slate-950 border border-slate-700 px-3 py-2 text-sm"
              />
              <button type="submit" className="rounded-lg bg-violet-600 hover:bg-violet-500 text-sm font-semibold py-2">
                Add Account
              </button>
            </form>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              {accounts.map((acc) => (
                <div key={acc.id} className="rounded-xl bg-slate-900 border border-slate-800 p-4 flex justify-between items-center">
                  <div>
                    <p className="font-semibold">{acc.name}</p>
                    <p className="text-xs text-slate-400">{acc.type} · {acc.currency}</p>
                  </div>
                  <p className="text-lg font-bold">{formatMoney(acc.currentBalance, acc.currency)}</p>
                </div>
              ))}
            </div>
          </section>
        )}

        {tab === "transactions" && (
          <section className="space-y-4">
            <form onSubmit={handleCreateTransaction} className="rounded-xl bg-slate-900 border border-slate-800 p-4 grid grid-cols-1 sm:grid-cols-3 gap-3">
              <select required value={txAccountId} onChange={(e) => setTxAccountId(e.target.value)} className="rounded-lg bg-slate-950 border border-slate-700 px-3 py-2 text-sm">
                <option value="">Select account</option>
                {accounts.map((a) => (
                  <option key={a.id} value={a.id}>{a.name}</option>
                ))}
              </select>
              <select required value={txCategoryId} onChange={(e) => setTxCategoryId(e.target.value)} className="rounded-lg bg-slate-950 border border-slate-700 px-3 py-2 text-sm">
                <option value="">Select category</option>
                {categories.map((c) => (
                  <option key={c.id} value={c.id}>{c.name}</option>
                ))}
              </select>
              <select value={txType} onChange={(e) => setTxType(e.target.value as TransactionType)} className="rounded-lg bg-slate-950 border border-slate-700 px-3 py-2 text-sm">
                <option value="EXPENSE">Expense</option>
                <option value="INCOME">Income</option>
              </select>
              <input required type="number" step="0.01" min="0.01" placeholder="Amount" value={txAmount} onChange={(e) => setTxAmount(e.target.value)} className="rounded-lg bg-slate-950 border border-slate-700 px-3 py-2 text-sm" />
              <input required placeholder="Description" value={txDesc} onChange={(e) => setTxDesc(e.target.value)} className="rounded-lg bg-slate-950 border border-slate-700 px-3 py-2 text-sm" />
              <div className="flex gap-2">
                <input required type="date" value={txDate} onChange={(e) => setTxDate(e.target.value)} className="flex-1 rounded-lg bg-slate-950 border border-slate-700 px-3 py-2 text-sm" />
                <button type="submit" className="rounded-lg bg-violet-600 hover:bg-violet-500 px-4 text-sm font-semibold">Add</button>
              </div>
            </form>

            <div className="flex items-center justify-between">
              <p className="text-xs text-slate-400">{txPage.totalElements} transaction(s)</p>
              <select value={filterType} onChange={(e) => setFilterType(e.target.value as "" | TransactionType)} className="rounded-lg bg-slate-900 border border-slate-700 px-2.5 py-1 text-xs">
                <option value="">All types</option>
                <option value="INCOME">Income</option>
                <option value="EXPENSE">Expense</option>
              </select>
            </div>

            <div className="space-y-2">
              {txPage.content.map((tx) => (
                <div key={tx.id} className="rounded-xl bg-slate-900 border border-slate-800 px-4 py-3 flex items-center justify-between gap-4">
                  <div>
                    <p className="text-sm font-medium">{tx.description}</p>
                    <p className="text-xs text-slate-400">{tx.occurredOn} · {tx.type}</p>
                  </div>
                  <div className="flex items-center gap-3">
                    <span className={`font-semibold text-sm ${tx.type === "INCOME" ? "text-emerald-400" : "text-rose-400"}`}>
                      {tx.type === "INCOME" ? "+" : "-"}{formatMoney(tx.amount)}
                    </span>
                    <button type="button" onClick={() => handleDeleteTransaction(tx.id)} className="text-xs text-slate-400 hover:text-rose-400">
                      Delete
                    </button>
                  </div>
                </div>
              ))}
            </div>
          </section>
        )}

        {tab === "goals" && (
          <section className="space-y-4">
            <form onSubmit={handleUpsertGoal} className="rounded-xl bg-slate-900 border border-slate-800 p-4 grid grid-cols-1 sm:grid-cols-3 gap-3">
              <select required value={goalCategoryId} onChange={(e) => setGoalCategoryId(e.target.value)} className="rounded-lg bg-slate-950 border border-slate-700 px-3 py-2 text-sm">
                <option value="">Select category</option>
                {categories.map((c) => (
                  <option key={c.id} value={c.id}>{c.name}</option>
                ))}
              </select>
              <input required type="number" step="0.01" min="0.01" placeholder="Monthly limit" value={goalLimit} onChange={(e) => setGoalLimit(e.target.value)} className="rounded-lg bg-slate-950 border border-slate-700 px-3 py-2 text-sm" />
              <button type="submit" className="rounded-lg bg-violet-600 hover:bg-violet-500 text-sm font-semibold py-2">
                Save Goal ({month})
              </button>
            </form>
          </section>
        )}
      </main>
    </div>
  );
}
