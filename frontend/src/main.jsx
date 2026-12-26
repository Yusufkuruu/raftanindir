import { createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router'
import '@fontsource-variable/bricolage-grotesque/index.css'
import '@fontsource-variable/source-sans-3/index.css'
import './stil.css'
import App from './App.jsx'

createRoot(document.getElementById('kok')).render(
  <BrowserRouter>
    <App />
  </BrowserRouter>,
)
