import { useEffect, useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router'
import { gonder, useIslem, useVeri } from '../api.js'
import { Alan, Bos, Hata, IlanSatiri, KITAP_DURUMU, Pencere, Raf, tl, TUR, useOturum, Yukleme } from '../ortak.jsx'

function AramaKutusu({ ilk = '' }) {
  const [q, setQ] = useState(ilk)
  const git = useNavigate()
  useEffect(() => setQ(ilk), [ilk])
  return (
    <form className="arama" role="search" onSubmit={(e) => { e.preventDefault(); if (q.trim().length > 1) git('/ara?q=' + encodeURIComponent(q.trim())) }}>
      <input type="search" aria-label="Ders kodu, kitap ya da yazar" placeholder="Ders kodu, kitap ya da yazar" value={q} onChange={(e) => setQ(e.target.value)} />
      <button className="ana">Ara</button>
    </form>
  )
}

export function Ana() {
  const { ben } = useOturum()
  const dersler = useVeri('/derslerim')
  const son = useVeri('/ilanlar/son')
  const oneriler = useVeri('/oneriler')
  const bu = dersler.veri?.filter((d) => d.donem.donemId === ben.donem?.donemId)
  return (
    <>
      <section className="giris-bolumu">
        <h1>Hangi dersin kitabı lazım?</h1>
        <AramaKutusu />
        {bu?.length > 0 && (
          <p className="ders-baglari">Bu dönemki derslerin:{' '}
            {bu.map(({ ders }) => <Link key={ders.dersKodu} to={'/ara?q=' + ders.dersKodu} title={ders.ad}>{ders.dersKodu}</Link>)}
          </p>
        )}
        {bu?.length === 0 && <p>Aldığın dersleri seçersen kitaplarına buradan tek tıkla ulaşırsın. <Link to="/derslerim">Derslerini seç</Link></p>}
      </section>
      {oneriler.veri?.length > 0 && (
        <p className="bilgi">Biten dönemden {oneriler.veri.length} kitap için satış önerin var. <Link to="/oneriler">Önerileri gör</Link></p>
      )}
      <section>
        <h2>Yeni ilanlar</h2>
        <Yukleme {...son} />
        {son.veri?.length === 0 && <Bos yol="/ilan-ver" dugme="İlan ver">Henüz yayında ilan yok. İlk kitabı sen koy.</Bos>}
        <ul className="ilanlar">{son.veri?.map((i) => <IlanSatiri key={i.ilanId} ilan={i} />)}</ul>
      </section>
    </>
  )
}

export function Ara() {
  const [p, setP] = useSearchParams()
  const q = p.get('q') ?? ''
  const sorgu = new URLSearchParams([...p].filter(([, d]) => d))
  const { veri, hata, yenile } = useVeri(q ? '/ara?' + sorgu : null)
  const [secili, setSecili] = useState(null)
  const [talep, setTalep] = useState(null)
  useEffect(() => setSecili(null), [q])
  const suz = (ad) => (e) => { const y = new URLSearchParams(p); e.target.value ? y.set(ad, e.target.value) : y.delete(ad); setP(y, { replace: true }) }

  const seciliKitap = veri?.kitaplar.find((k) => k.kitap.kitapId === secili)
  const ilanlar = veri?.ilanlar.filter((i) => !secili || i.kitap.kitapId === secili) ?? []
  const suzuldu = ['tur', 'enAzDurum', 'azamiFiyat'].some((a) => p.get(a))
  const ders = veri?.dersler.length === 1 ? veri.dersler[0] : null
  return (
    <>
      <AramaKutusu ilk={q} />
      <Yukleme veri={veri} hata={hata} yenile={yenile} />
      {veri && veri.kitaplar.length === 0 && <Bos yol="/ilan-ver" dugme="Kitabı kataloğa ekle">"{q}" için kitap bulunamadı. Ders kodunu BMT-315 biçiminde dene ya da elindeki kitabı sen ekle.</Bos>}
      {veri?.kitaplar.length > 0 && (
        <>
          <h1>{ders ? `${ders.dersKodu} ${ders.ad}` : `"${q}" için ${veri.kitaplar.length} kitap`}</h1>
          <Raf dersKodu={ders?.dersKodu} kitaplar={veri.kitaplar} secili={secili} sec={setSecili} />
          <p className="soluk raf-notu">{seciliKitap ? 'Bütün kitaplara dönmek için sırta yeniden dokun.' : 'Kesik çizgili yerlerde henüz ilan yok. Bir kitaba dokun, ayrıntısını gör.'}</p>

          {seciliKitap && <KitapBilgisi k={seciliKitap} talepAc={() => setTalep(seciliKitap)} />}

          <section className="sonuclar">
            <form className="suzgec" onSubmit={(e) => e.preventDefault()}>
              <Alan ad="Tür"><select value={p.get('tur') ?? ''} onChange={suz('tur')}><option value="">Hepsi</option>{Object.entries(TUR).map(([k, a]) => <option key={k} value={k}>{a}</option>)}</select></Alan>
              <Alan ad="En az durum"><select value={p.get('enAzDurum') ?? ''} onChange={suz('enAzDurum')}><option value="">Fark etmez</option>{Object.entries(KITAP_DURUMU).map(([k, a]) => <option key={k} value={k}>{a}</option>)}</select></Alan>
              <Alan ad="En çok (TL)"><input type="number" min="0" value={p.get('azamiFiyat') ?? ''} onChange={suz('azamiFiyat')} /></Alan>
              <Alan ad="Sırala"><select value={p.get('sirala') ?? ''} onChange={suz('sirala')}><option value="">En yeni</option><option value="fiyat">En ucuz</option><option value="durum">En iyi durumda</option></select></Alan>
            </form>
            <div>
              <h2>{ilanlar.length} ilan</h2>
              {ilanlar.length === 0 && (
                <div className="bos">
                  <p>{suzuldu ? 'Bu süzgeçlere uyan ilan yok.' : 'Şu an ilan yok. Talep bırakırsan ilan çıkınca haber veririz.'}</p>
                  {suzuldu ? <button onClick={() => setP({ q })}>Süzgeçleri temizle</button>
                    : <button className="ana" onClick={() => setTalep(seciliKitap ?? veri.kitaplar[0])}>Talep bırak</button>}
                </div>
              )}
              <ul className="ilanlar">{ilanlar.map((i) => <IlanSatiri key={i.ilanId} ilan={i} />)}</ul>
            </div>
          </section>
        </>
      )}
      {talep && <TalepPenceresi kitaplar={veri.kitaplar} ilk={talep} kapat={() => setTalep(null)} bitti={() => { setTalep(null); yenile() }} />}
    </>
  )
}

function KitapBilgisi({ k, talepAc }) {
  return (
    <section className="kitap-bilgi">
      <div>
        <h2>{k.kitap.ad}</h2>
        <p>{k.kitap.yazar}{k.kitap.baski ? `, ${k.kitap.baski}. baskı` : ''}</p>
        <p className="soluk">{k.dersler.map((d) => `${d.dersKodu} ${d.kaynakTuru === 'ZORUNLU' ? 'zorunlu kaynak' : 'yardımcı kaynak'}`).join(', ')}</p>
      </div>
      <dl>
        <div><dt>Yenisi</dt><dd>{tl(k.kitap.yeniFiyat)}</dd></div>
        <div><dt>En ucuz ilan</dt><dd>{k.enDusukFiyat == null ? 'Yok' : tl(k.enDusukFiyat)}</dd></div>
        <div><dt>Kütüphanede</dt><dd>{k.kutuphane ? (k.kutuphane.kopyaSayisi ? `${k.kutuphane.kopyaSayisi} kopya${k.kutuphane.yerNo ? ', ' + k.kutuphane.yerNo : ''}` : 'Kopya yok') : 'Bilgi girilmemiş'}</dd></div>
      </dl>
      {k.talepVar ? <p><Link to="/taleplerim">Talebin açık</Link>, ilan çıkınca haber vereceğiz.</p> : <button onClick={talepAc}>Talep bırak</button>}
    </section>
  )
}

function TalepPenceresi({ kitaplar, ilk, kapat, bitti }) {
  const [kitapId, setKitapId] = useState(ilk.kitap.kitapId)
  const [ust, setUst] = useState('')
  const { mesgul, hata, calistir } = useIslem()
  return (
    <Pencere baslik="Talep bırak" kapat={kapat}>
      <form onSubmit={async (e) => { e.preventDefault(); if (await calistir(() => gonder('/talepler', { kitapId, ustFiyat: ust ? Number(ust) : null }))) bitti() }}>
        <Alan ad="Kitap"><select value={kitapId} onChange={(e) => setKitapId(Number(e.target.value))}>{kitaplar.map((k) => <option key={k.kitap.kitapId} value={k.kitap.kitapId}>{k.kitap.ad}</option>)}</select></Alan>
        <Alan ad="En çok ne kadar verirsin? (TL)" ipucu="Boş bırakırsan her fiyattaki ilan için haber veririz."><input type="number" min="1" step="0.01" value={ust} onChange={(e) => setUst(e.target.value)} /></Alan>
        <Hata>{hata}</Hata>
        <button className="ana" disabled={mesgul}>Talep bırak</button>
      </form>
    </Pencere>
  )
}
