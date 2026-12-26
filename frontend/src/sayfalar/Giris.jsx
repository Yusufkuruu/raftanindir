import { useState } from 'react'
import { Link } from 'react-router'
import { gonder, useIslem } from '../api.js'
import { Alan, Hata } from '../ortak.jsx'

const VITRIN = [['BMT\n317', 'Algoritmalar', 'petrol', 236], ['BMT\n311', 'Veri Tabanı Yönetim Sistemleri', 'hardal', 262], ['BMT\n315', 'Yazılım Mühendisliği', 'kirmizi', 224],
  ['', '', 'yok', 246], ['BMT\n305', 'Biçimsel Diller ve Otomata', 'lacivert', 256], ['BMT\n321', 'Bilgisayar Ağları', 'yesil', 230], ['BMT\n322', 'İşletim Sistemleri', 'mor', 250]]

export function Giris({ girildi }) {
  const [mod, setMod] = useState('giris')
  const [f, setF] = useState({ adSoyad: '', eposta: '', parola: '', kod: '', aydinlatmaOkundu: false })
  const [bilgi, setBilgi] = useState(null)
  const { mesgul, hata, setHata, calistir } = useIslem()
  const yaz = (ad) => (e) => setF({ ...f, [ad]: e.target.type === 'checkbox' ? e.target.checked : e.target.value })
  const gec = (m, b = null) => { setMod(m); setBilgi(b); setHata(null) }

  const isler = {
    giris: async () => {
      try {
        girildi(await gonder('/hesap/giris', { eposta: f.eposta, parola: f.parola }))
      } catch (h) {
        if (h.kod !== 428) throw h
        gec('dogrula', h.message)
      }
    },
    kayit: async () => {
      await gonder('/hesap/kayit', { adSoyad: f.adSoyad, eposta: f.eposta, parola: f.parola, aydinlatmaOkundu: f.aydinlatmaOkundu })
      gec('dogrula', f.eposta + ' adresine 6 haneli bir kod gönderdik.')
    },
    dogrula: async () => girildi(await gonder('/hesap/dogrula', { eposta: f.eposta, kod: f.kod })),
    unuttum: async () => {
      await gonder('/hesap/parola-kodu', { eposta: f.eposta })
      setF({ ...f, parola: '', kod: '' })
      gec('sifirla', 'Bu adresle bir hesap varsa kod gönderdik.')
    },
    sifirla: async () => {
      await gonder('/hesap/parola-sifirla', { eposta: f.eposta, kod: f.kod, yeniParola: f.parola })
      gec('giris', 'Parolan değişti. Yeni parolanla giriş yap.')
    },
  }
  const baslik = { giris: 'Giriş yap', kayit: 'Kayıt ol', dogrula: 'E-postanı doğrula', unuttum: 'Parolanı sıfırla', sifirla: 'Yeni parola belirle' }[mod]
  const dugme = { giris: 'Giriş yap', kayit: 'Kayıt ol', dogrula: 'Doğrula', unuttum: 'Kod gönder', sifirla: 'Parolayı değiştir' }[mod]

  return (
    <div className="karsilama">
      <section className="vitrin">
        <p className="logo">Raftanİndir</p>
        <h1>Dersinin kitabı bir üst dönemin rafında.</h1>
        <p>Ders kodunu yaz, kampüsteki ikinci el kitapları gör. Al, takas et ya da bağışla.</p>
        <ul className="raf" aria-hidden="true">
          {VITRIN.map(([kod, ad, renk, boy], i) => (
            <li key={i}><div className={'sirt ' + renk} style={{ height: boy }}><span className="sirt-ad">{ad}</span>{kod && <span className="sirt-etiket">{kod}</span>}</div></li>
          ))}
        </ul>
      </section>
      <section className="giris-kutu">
        <form onSubmit={(e) => { e.preventDefault(); calistir(isler[mod]) }}>
          <h2>{baslik}</h2>
          {bilgi && <p className="bilgi" role="status">{bilgi}</p>}
          {mod === 'kayit' && <Alan ad="Ad soyad"><input required maxLength={120} autoComplete="name" value={f.adSoyad} onChange={yaz('adSoyad')} /></Alan>}
          {mod !== 'dogrula' && mod !== 'sifirla' && (
            <Alan ad="E-posta" ipucu={mod === 'kayit' ? 'Üniversite e-postanla kayıt olabilirsin.' : null}>
              <input required type="email" autoComplete="username" value={f.eposta} onChange={yaz('eposta')} />
            </Alan>
          )}
          {(mod === 'dogrula' || mod === 'sifirla') && (
            <Alan ad="6 haneli kod"><input required inputMode="numeric" autoComplete="one-time-code" pattern="\d{6}" maxLength={6} value={f.kod} onChange={yaz('kod')} /></Alan>
          )}
          {['giris', 'kayit', 'sifirla'].includes(mod) && (
            <Alan ad={mod === 'sifirla' ? 'Yeni parola' : 'Parola'} ipucu={mod !== 'giris' ? 'En az 8 karakter, bir harf ve bir rakam.' : null}>
              <input required type="password" minLength={mod === 'giris' ? 1 : 8} maxLength={72} autoComplete={mod === 'giris' ? 'current-password' : 'new-password'} value={f.parola} onChange={yaz('parola')} />
            </Alan>
          )}
          {mod === 'kayit' && (
            <label className="onay"><input type="checkbox" required checked={f.aydinlatmaOkundu} onChange={yaz('aydinlatmaOkundu')} /><span><Link to="/aydinlatma" target="_blank">Aydınlatma metnini</Link> okudum.</span></label>
          )}
          <Hata>{hata}</Hata>
          <button className="ana" disabled={mesgul}>{dugme}</button>
          <div className="giris-alt">
            {mod === 'giris' && <><button type="button" className="yalin" onClick={() => gec('kayit')}>Hesabın yok mu? Kayıt ol</button><button type="button" className="yalin" onClick={() => gec('unuttum')}>Parolamı unuttum</button></>}
            {mod === 'dogrula' && <button type="button" className="yalin" onClick={() => calistir(async () => { await gonder('/hesap/kod-yenile', { eposta: f.eposta }); setBilgi('Son bir dakikada kod istemediysen yeni kod yolda.') })}>Yeni kod gönder</button>}
            {mod !== 'giris' && <button type="button" className="yalin" onClick={() => gec('giris')}>Girişe dön</button>}
          </div>
        </form>
      </section>
    </div>
  )
}

export function Aydinlatma() {
  return (
    <main className="dar">
      <h1>Aydınlatma metni</h1>
      <p>Raftanİndir, Gazi Üniversitesi BMT-315 dersinin dönem projesidir. Bu metin 6698 sayılı Kanun'a göre hangi verini neden işlediğimizi anlatır.</p>
      <h2>İşlenen veriler</h2>
      <p>Adın, üniversite e-postan, seçtiğin dersler, ilanların, tekliflerin, mesajların ve değerlendirmelerin. Parolan yalnızca geri çevrilemeyen özet olarak saklanır.</p>
      <h2>Neden işlenir</h2>
      <p>Kitap ilanlarını yayımlamak, alıcı ile satıcıyı buluşturmak ve seni işlemlerinden haberdar etmek için. Yönetici raporları kişi adı içermez.</p>
      <h2>Kim görür</h2>
      <p>Adını ilanlarına bakanlar ve işlem yaptığın kişiler görür. E-postan başka kullanıcılara gösterilmez.</p>
      <h2>Ne kadar saklanır</h2>
      <p>Kapanan ilanların fotoğraf ve mesajları bir yıl sonra silinir. Hesabını sildiğinde adın, e-postan, mesajların ve ders seçimlerin hemen silinir; tamamlanan satışlar isimsiz kalır.</p>
      <h2>Hakların</h2>
      <p>Verilerine erişebilir, düzeltilmesini isteyebilir ve Hesap sayfasından hesabını kendin silebilirsin.</p>
    </main>
  )
}
