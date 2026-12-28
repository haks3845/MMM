import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './index.css'
// 메인이 하는건 모든일을 처리하는 app을 부른다
import App from './App.jsx'

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <App />
  </StrictMode>,
)
