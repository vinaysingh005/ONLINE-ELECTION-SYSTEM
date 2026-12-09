import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  ShieldCheck,
  Vote,
  BarChart3,
  Lock,
  UserCheck,
  CheckCircle2,
  ArrowRight,
  Calendar,
  Users,
  Info,
  Mail,
  Globe,
} from 'lucide-react';
import { publicApi } from '../services/api';
import { useAuth } from '../context/AuthContext';
import StatusBadge from '../components/StatusBadge';

export default function LandingPage() {
  const { isAuthenticated, isAdmin } = useAuth();
  const [overview, setOverview] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    publicApi
      .overview()
      .then(setOverview)
      .catch(() => setOverview(null))
      .finally(() => setLoading(false));
  }, []);

  const features = [
    {
      icon: Lock,
      title: 'Role-Based JWT Security',
      desc: 'Stateless authentication with BCrypt password hashing, token revocation on logout, and strict Spring Security authorization.',
    },
    {
      icon: UserCheck,
      title: 'Verified Voter Registry',
      desc: 'Unique voter ID generation, administrative eligibility verification, and real-time account status enforcement.',
    },
    {
      icon: Vote,
      title: 'Decoupled Ballot Storage',
      desc: 'Participation status and ballot selections are persisted in separate tables so voter choices are not exposed to admins.',
    },
    {
      icon: BarChart3,
      title: 'Live Analytics & Export',
      desc: 'Interactive Recharts visualizations, automated turnout calculations, winner determination, and CSV/PDF reporting.',
    },
  ];

  const steps = [
    { num: '01', title: 'Register Account', desc: 'Submit your details to receive a unique Voter ID.' },
    { num: '02', title: 'Eligibility Check', desc: 'Administrators verify your registration before polls open.' },
    { num: '03', title: 'Cast Confidential Ballot', desc: 'Review candidates, confirm selection, and obtain a receipt code.' },
    { num: '04', title: 'Inspect Published Results', desc: 'View official tallies and analytics once results are published.' },
  ];

  return (
    <div className="min-h-screen flex flex-col bg-white text-slate-900">
      {/* Top Navbar */}
      <header className="sticky top-0 z-30 border-b border-slate-200/80 bg-white/95 backdrop-blur">
        <div className="mx-auto flex h-16 max-w-7xl items-center justify-between px-4 sm:px-6 lg:px-8">
          <Link to="/" className="flex items-center gap-2.5">
            <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-navy-800 text-white">
              <ShieldCheck className="h-5 w-5" />
            </div>
            <span className="text-lg font-extrabold tracking-tight text-navy-950">CivicVote</span>
          </Link>

          <nav className="hidden md:flex items-center gap-8 text-sm font-medium text-slate-600">
            <a href="#about" className="hover:text-navy-800 transition-colors">About</a>
            <a href="#features" className="hover:text-navy-800 transition-colors">Features</a>
            <a href="#how-it-works" className="hover:text-navy-800 transition-colors">How It Works</a>
            <a href="#elections" className="hover:text-navy-800 transition-colors">Elections</a>
          </nav>

          <div className="flex items-center gap-3">
            {isAuthenticated ? (
              <Link to={isAdmin ? '/admin' : '/voter'} className="btn-primary">
                Go to Dashboard
                <ArrowRight className="h-4 w-4" />
              </Link>
            ) : (
              <>
                <Link to="/login" className="btn-secondary">
                  Sign In
                </Link>
                <Link to="/register" className="btn-primary">
                  Register to Vote
                </Link>
              </>
            )}
          </div>
        </div>
      </header>

      {/* Hero Section */}
      <section className="relative overflow-hidden bg-gradient-to-br from-navy-950 via-navy-900 to-navy-800 text-white">
        <div className="absolute inset-0 bg-[radial-gradient(circle_at_top_right,rgba(96,141,250,0.22),transparent_50%)]" />
        <div className="relative mx-auto max-w-7xl px-4 py-20 sm:px-6 lg:px-8 lg:py-24">
          <div className="grid gap-12 lg:grid-cols-12 lg:items-center">
            <div className="lg:col-span-7">
              <span className="inline-flex items-center gap-2 rounded-full bg-white/10 px-3.5 py-1 text-xs font-semibold text-navy-200 ring-1 ring-white/15">
                <CheckCircle2 className="h-3.5 w-3.5 text-emerald-400" />
                Enterprise-Grade Digital Election Platform (Academic Simulation)
              </span>
              <h1 className="mt-5 text-4xl font-extrabold tracking-tight sm:text-5xl lg:text-[3.25rem] leading-tight">
                Transparent, Structured &amp; Auditable Online Elections.
              </h1>
              <p className="mt-5 max-w-2xl text-base sm:text-lg text-slate-300 leading-relaxed">
                CivicVote streamlines institutional elections from voter registration and candidate
                nominations to time-boxed ballot casting, decoupled ballot storage, and real-time
                analytics.
              </p>

              <div className="mt-8 flex flex-wrap gap-4">
                <Link
                  to={isAuthenticated ? (isAdmin ? '/admin' : '/voter') : '/register'}
                  className="inline-flex items-center gap-2 rounded-lg bg-white px-6 py-3 text-sm font-bold text-navy-950 shadow-lg hover:bg-navy-50 transition-all"
                >
                  {isAuthenticated ? 'Open Workspace' : 'Register as Voter'}
                  <ArrowRight className="h-4 w-4" />
                </Link>
                <Link
                  to="/login"
                  className="inline-flex items-center gap-2 rounded-lg border border-white/25 bg-white/10 px-6 py-3 text-sm font-semibold text-white hover:bg-white/20 transition-all"
                >
                  Portal Sign In
                </Link>
              </div>

              <div className="mt-8 flex items-start gap-2.5 rounded-xl border border-amber-400/25 bg-amber-500/10 p-3.5 text-xs text-amber-100 max-w-2xl">
                <Info className="h-4 w-4 text-amber-300 shrink-0 mt-0.5" />
                <p>
                  <strong>Academic Demonstration Notice:</strong> This platform implements a clearly
                  documented simulated election workflow with decoupled ballot tables. It is designed
                  for educational and campus/organizational demonstrations, not legally certified public
                  elections.
                </p>
              </div>
            </div>

            <div className="lg:col-span-5">
              <div className="rounded-2xl border border-white/15 bg-white/10 backdrop-blur-md p-6 shadow-2xl">
                <h2 className="text-sm font-bold uppercase tracking-wider text-navy-200">
                  Live Platform Snapshot
                </h2>
                <div className="mt-5 grid grid-cols-2 gap-4">
                  <div className="rounded-xl bg-navy-950/60 p-4 border border-white/10">
                    <p className="text-xs text-slate-400">Active Polls</p>
                    <p className="mt-1 text-3xl font-extrabold text-white">
                      {loading ? '—' : overview?.activeElectionsCount ?? 0}
                    </p>
                  </div>
                  <div className="rounded-xl bg-navy-950/60 p-4 border border-white/10">
                    <p className="text-xs text-slate-400">Verified Voters</p>
                    <p className="mt-1 text-3xl font-extrabold text-emerald-400">
                      {loading ? '—' : overview?.verifiedVotersCount ?? 0}
                    </p>
                  </div>
                  <div className="rounded-xl bg-navy-950/60 p-4 border border-white/10">
                    <p className="text-xs text-slate-400">Total Elections</p>
                    <p className="mt-1 text-3xl font-extrabold text-white">
                      {loading ? '—' : overview?.totalElectionsCount ?? 0}
                    </p>
                  </div>
                  <div className="rounded-xl bg-navy-950/60 p-4 border border-white/10">
                    <p className="text-xs text-slate-400">Candidates</p>
                    <p className="mt-1 text-3xl font-extrabold text-sky-300">
                      {loading ? '—' : overview?.totalCandidatesCount ?? 0}
                    </p>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* About & Features */}
      <section id="about" className="py-16 sm:py-20 bg-slate-50 border-b border-slate-200/70">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="max-w-2xl">
            <p className="text-xs font-bold uppercase tracking-widest text-navy-700">About CivicVote</p>
            <h2 className="mt-2 text-3xl font-extrabold tracking-tight text-slate-900">
              Built for Governance Integrity &amp; Clarity
            </h2>
            <p className="mt-3 text-base text-slate-600 leading-relaxed">
              Designed on a Spring Boot 3, Java 21, MySQL 8, and React architecture, CivicVote enforces
              server-side election time windows, single-vote database constraints, and strict separation
              between voter identity records and cast ballot choices.
            </p>
          </div>

          <div id="features" className="mt-12 grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
            {features.map((f) => {
              const Icon = f.icon;
              return (
                <div key={f.title} className="card p-6 hover:shadow-md transition-shadow">
                  <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-navy-50 text-navy-800">
                    <Icon className="h-5 w-5" />
                  </div>
                  <h3 className="mt-4 text-base font-bold text-slate-900">{f.title}</h3>
                  <p className="mt-2 text-sm text-slate-600 leading-relaxed">{f.desc}</p>
                </div>
              );
            })}
          </div>
        </div>
      </section>

      {/* How It Works */}
      <section id="how-it-works" className="py-16 sm:py-20 bg-white">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="text-center max-w-2xl mx-auto">
            <p className="text-xs font-bold uppercase tracking-widest text-navy-700">Workflow</p>
            <h2 className="mt-2 text-3xl font-extrabold tracking-tight text-slate-900">
              How Voting Works
            </h2>
          </div>

          <div className="mt-12 grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
            {steps.map((s) => (
              <div key={s.num} className="relative rounded-2xl border border-slate-200 bg-slate-50/70 p-6">
                <span className="text-2xl font-black text-navy-200">{s.num}</span>
                <h3 className="mt-2 text-base font-bold text-slate-900">{s.title}</h3>
                <p className="mt-1.5 text-sm text-slate-600">{s.desc}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* Public Elections Feed */}
      <section id="elections" className="py-16 sm:py-20 bg-slate-50 border-t border-slate-200/70">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="flex flex-wrap items-end justify-between gap-4">
            <div>
              <p className="text-xs font-bold uppercase tracking-widest text-navy-700">Live Schedule</p>
              <h2 className="mt-2 text-3xl font-extrabold tracking-tight text-slate-900">
                Active &amp; Upcoming Elections
              </h2>
            </div>
            <Link to="/login" className="btn-primary">
              Sign In to Participate
              <ArrowRight className="h-4 w-4" />
            </Link>
          </div>

          <div className="mt-8 grid gap-6 md:grid-cols-2 lg:grid-cols-3">
            {loading ? (
              <div className="col-span-full text-center py-10 text-sm text-slate-500">
                Loading live elections...
              </div>
            ) : !overview?.featuredElections?.length ? (
              <div className="col-span-full card p-10 text-center text-sm text-slate-500">
                No published elections are currently scheduled.
              </div>
            ) : (
              overview.featuredElections.map((election) => (
                <div key={election.id} className="card flex flex-col justify-between p-6">
                  <div>
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-xs font-bold uppercase tracking-wider text-navy-700">
                        {election.electionType}
                      </span>
                      <StatusBadge status={election.status} />
                    </div>
                    <h3 className="mt-3 text-lg font-bold text-slate-900">{election.title}</h3>
                    <p className="mt-2 text-sm text-slate-600 line-clamp-3">{election.description}</p>
                  </div>

                  <div className="mt-6 pt-4 border-t border-slate-100 space-y-2 text-xs text-slate-500">
                    <div className="flex items-center gap-2">
                      <Calendar className="h-4 w-4 text-slate-400" />
                      <span>
                        {new Date(election.startDate).toLocaleDateString()} &ndash;{' '}
                        {new Date(election.endDate).toLocaleDateString()}
                      </span>
                    </div>
                    <div className="flex items-center justify-between">
                      <span className="inline-flex items-center gap-1.5">
                        <Users className="h-4 w-4 text-slate-400" />
                        {election.candidateCount} Candidates
                      </span>
                      <span className="font-semibold text-navy-800">
                        {election.totalVotesCast} Ballots Cast
                      </span>
                    </div>
                  </div>
                </div>
              ))
            )}
          </div>
        </div>
      </section>

      {/* Footer */}
      <footer className="bg-navy-950 text-slate-400 py-12 mt-auto">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 grid gap-8 md:grid-cols-3">
          <div>
            <div className="flex items-center gap-2 text-white">
              <ShieldCheck className="h-5 w-5 text-navy-400" />
              <span className="font-bold text-base">CivicVote Election System</span>
            </div>
            <p className="mt-3 text-xs leading-relaxed text-slate-400">
              Full-stack academic demonstration built with Java 21, Spring Boot 3, MySQL 8, and React.
            </p>
          </div>
          <div>
            <h4 className="text-xs font-bold uppercase tracking-wider text-white">Quick Links</h4>
            <ul className="mt-3 space-y-2 text-xs">
              <li><Link to="/login" className="hover:text-white">Voter &amp; Admin Login</Link></li>
              <li><Link to="/register" className="hover:text-white">Voter Registration</Link></li>
              <li><Link to="/forgot-password" className="hover:text-white">Password Recovery</Link></li>
            </ul>
          </div>
          <div>
            <h4 className="text-xs font-bold uppercase tracking-wider text-white">Support &amp; Contact</h4>
            <div className="mt-3 space-y-2 text-xs">
              <p className="flex items-center gap-2"><Mail className="h-3.5 w-3.5" /> electoral-desk@civicvote.local</p>
              <p className="flex items-center gap-2"><Globe className="h-3.5 w-3.5" /> Institutional Governance Portal</p>
            </div>
          </div>
        </div>
      </footer>
    </div>
  );
}
