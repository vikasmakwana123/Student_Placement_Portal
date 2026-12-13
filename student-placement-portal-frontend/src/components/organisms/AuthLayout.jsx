import { Brand } from '../atoms/Brand'

export function AuthLayout({ children, wide = false }) {
  return (
    <main className={`app-shell${wide ? ' app-shell-wide' : ''}`}>
      {!wide && (
        <aside className="story-panel">
          <Brand />
          <div className="story-copy">
            <span className="eyebrow"><span className="eyebrow-dot" /> THE NEXT STEP STARTS HERE</span>
            <h1>Where ambition<br />meets opportunity.</h1>
            <p>One place for students, colleges, and companies to make meaningful career connections.</p>
          </div>
          <div className="story-footer">
            <div className="avatar-stack" aria-hidden="true">
              <span>AS</span><span>PM</span><span>RK</span><span>+</span>
            </div>
            <span>Building brighter careers, together.</span>
          </div>
          <div className="decor decor-one" />
          <div className="decor decor-two" />
        </aside>
      )}
      <section className="form-panel">
        {!wide && <Brand mobile />}
        {children}
        <footer className="legal-footer">© 2026 CampusConnect <span>·</span> Your future, connected.</footer>
      </section>
    </main>
  )
}
