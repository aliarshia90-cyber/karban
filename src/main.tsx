import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import './index.css';
import { KarbanApp } from './ui/KarbanApp';
import { KarbanProvider } from './ui/state/useKarbanApp';

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <KarbanProvider>
      <KarbanApp />
    </KarbanProvider>
  </StrictMode>
);
