import { useEffect, useRef, useState } from 'react';
import { api } from '../api.js';

const suggestions = [
  'How should I pick a good seat for studying before exams?',
  'What should I keep in mind when reserving a study space?',
  'What is Redis? Explain in two sentences.',
];

export default function Chat() {
  const [messages, setMessages] = useState([]);     // [{role, content}]
  const [input, setInput] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [info, setInfo] = useState('');
  const endRef = useRef(null);

  useEffect(() => { endRef.current?.scrollIntoView({ behavior: 'smooth' }); }, [messages, busy]);

  async function send(text) {
    const content = text.trim();
    if (!content || busy) return;
    const next = [...messages, { role: 'user', content }];
    setMessages(next); setInput(''); setBusy(true); setError('');
    try {
      // Konuşma geçmişi tarayıcıda tutulur ve her istekte Ollama'ya (Spring üzerinden) gönderilir.
      const { data } = await api.chat(next);
      setMessages([...next, { role: 'assistant', content: data.reply }]);
      setInfo(`${data.model}, ${(data.ms / 1000).toFixed(1)} sn`);
    } catch (e) {
      setError(e.message);
      setMessages(messages);   // başarısız mesajı geçmişten çıkar (tekrar denemede çift gitmesin)
      setInput(content);       // yazdığı metin kaybolmasın
    } finally { setBusy(false); }
  }

  return (
    <section className="chat">
      <header className="page-head">
        <div>
          <h1>Çalışma asistanı</h1>
          <p className="lede">Yerel Ollama sunucusunda çalışan llama3.2 modeli İngilizce cevap verir. Soruların bilgisayarından dışarı çıkmaz.</p>
        </div>
        {info && <div className="stamp stamp-miss"><strong>Son yanıt</strong><span>{info}</span></div>}
      </header>

      <div className="chat-log" aria-live="polite">
        {messages.length === 0 && (
          <div className="chat-empty">
            <p>Bir soru yazın ya da aşağıdakilerden birini deneyin.</p>
            <div className="chips">
              {suggestions.map((s) => <button key={s} className="chip" onClick={() => send(s)}>{s}</button>)}
            </div>
          </div>
        )}
        {messages.map((m, i) => (
          <div key={i} className={`bubble ${m.role}`}>{m.content}</div>
        ))}
        {busy && <div className="bubble assistant pending">Asistan yanıt yazıyor…</div>}
        <div ref={endRef} />
      </div>

      {error && <p className="msg error" role="alert">{error} Ollama sunucusunun çalıştığından emin olun.</p>}

      <form className="chat-input" onSubmit={(e) => { e.preventDefault(); send(input); }}>
        <textarea rows="2" value={input} placeholder="Mesajınızı yazın"
                  onChange={(e) => setInput(e.target.value)}
                  onKeyDown={(e) => { if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); send(input); } }} />
        <button className="btn primary" type="submit" disabled={busy || !input.trim()}>Gönder</button>
        {messages.length > 0 && <button className="btn" type="button" onClick={() => setMessages([])}>Yeni sohbet</button>}
      </form>
    </section>
  );
}
