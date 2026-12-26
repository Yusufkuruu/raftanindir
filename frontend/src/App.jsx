import { useCallback, useEffect, useState } from 'react'
import { Link, Navigate, NavLink, Route, Routes, useLocation } from 'react-router'
import { api, gonder } from './api.js'
import { Oturum } from './ortak.jsx'
import { Aydinlatma, Giris } from './sayfalar/Giris.jsx'
import { Ana, Ara } from './sayfalar/Ara.jsx'
import { IlanDetay } from './sayfalar/IlanDetay.jsx'
import { IlanFormu, Ilanlarim } from './sayfalar/Ilanlarim.jsx'
import { Teklifler, Teslimler } from './sayfalar/Teklifler.jsx'
import { Gorusme, Mesajlar } from './sayfalar/Mesajlar.jsx'
import { Bildirimler, Derslerim, Hesap, Oneriler, Taleplerim } from './sayfalar/Hesap.jsx'
import { Denetim, DonemBitir, Katalog, Raporlar, Sikayetler } from './sayfalar/Yonetim.jsx'

const OGRENCI = [['/', 'Kitap ara'], ['/ilanlarim', 'İlanlarım'], ['/teklifler', 'Teklifler'], ['/teslimler', 'Teslimler'], ['/mesajlar', 'Mesajlar']]
const YONETICI = [['/', 'Katalog'], ['/sikayetler', 'Şikâyetler'], ['/donem', 'Dönem'], ['/raporlar', 'Raporlar'], ['/denetim', 'Denetim kaydı']]

export default function App() {
  const [ben, setBen] = useState(undefined)
  const konum = useLocation()
  const yenile = useCallback(() => api('/hesap/ben').then(setBen).catch(() => setBen((b) => b ?? null)), [])

  useEffect(() => {
    yenile()
    const bitti = () => setBen(null)
    window.addEventListener('oturum-bitti', bitti)
    const t = setInterval(() => document.visibilityState === 'visible' && yenile(), 20000)
    return () => {
      window.removeEventListener('oturum-bitti', bitti)
      clearInterval(t)
    }
  }, [yenile])

  useEffect(() => {
    window.scrollTo(0, 0)
    yenile()
  }, [konum.pathname, yenile])

  if (ben === undefined) return null
  if (konum.pathname === '/aydinlatma') return <Aydinlatma />
  if (!ben) return <Giris girildi={setBen} />

  const yonetici = ben.rol === 'YONETICI'
  return (
    <Oturum.Provider value={{ ben, yenile, setBen }}>
      <Baslik ben={ben} menu={yonetici ? YONETICI : OGRENCI} yonetici={yonetici} cikis={() => gonder('/hesap/cikis').finally(() => setBen(null))} />
      <main>
        <Routes>
          <Route path="/ilan/:id" element={<IlanDetay />} />
          <Route path="/bildirimler" element={<Bildirimler />} />
          <Route path="/hesap" element={<Hesap />} />
          {yonetici ? (
            <>
              <Route path="/" element={<Katalog />} />
              <Route path="/sikayetler" element={<Sikayetler />} />
              <Route path="/donem" element={<DonemBitir />} />
              <Route path="/raporlar" element={<Raporlar />} />
              <Route path="/denetim" element={<Denetim />} />
            </>
          ) : (
            <>
              <Route path="/" element={<Ana />} />
              <Route path="/ara" element={<Ara />} />
              <Route path="/ilan-ver" element={<IlanFormu key="yeni" />} />
              <Route path="/ilan-duzenle/:id" element={<IlanFormu key="duzenle" />} />
              <Route path="/ilanlarim" element={<Ilanlarim />} />
              <Route path="/teklifler" element={<Teklifler />} />
              <Route path="/teslimler" element={<Teslimler />} />
              <Route path="/mesajlar" element={<Mesajlar />} />
              <Route path="/mesajlar/:ilanId/:karsiId" element={<Gorusme />} />
              <Route path="/derslerim" element={<Derslerim />} />
              <Route path="/taleplerim" element={<Taleplerim />} />
              <Route path="/oneriler" element={<Oneriler />} />
            </>
          )}
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </main>
    </Oturum.Provider>
  )
}

function Baslik({ ben, menu, yonetici, cikis }) {
  const konum = useLocation()
  return (
    <header className="ust">
      <div className="ust-ic">
        <Link to="/" className="logo">Raftanİndir</Link>
        <nav aria-label="Ana menü">
          {menu.map(([yol, ad]) => (
            <NavLink key={yol} to={yol} end={yol === '/'}>
              {ad}
              {yol === '/mesajlar' && ben.okunmamisMesaj > 0 && <span className="sayac">{ben.okunmamisMesaj}<span className="gizli"> okunmamış</span></span>}
            </NavLink>
          ))}
        </nav>
        <div className="ust-sag">
          {!yonetici && <Link to="/ilan-ver" className="dugme ana">İlan ver</Link>}
          <NavLink to="/bildirimler">Bildirimler{ben.okunmamisBildirim > 0 && <span className="sayac">{ben.okunmamisBildirim}<span className="gizli"> okunmamış</span></span>}</NavLink>
          <details className="menu" key={konum.pathname}>
            <summary>{ben.adSoyad}</summary>
            <div>
              {!yonetici && (
                <>
                  <Link to="/derslerim">Derslerim</Link>
                  <Link to="/taleplerim">Taleplerim</Link>
                  <Link to="/oneriler">Satış önerileri</Link>
                </>
              )}
              <Link to="/hesap">Hesap</Link>
              <button type="button" className="yalin" onClick={cikis}>Çıkış yap</button>
            </div>
          </details>
        </div>
      </div>
    </header>
  )
}
