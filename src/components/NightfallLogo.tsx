import React from 'react';

interface NightfallLogoProps {
  className?: string;
}

export const NightfallLogo: React.FC<NightfallLogoProps> = ({ className = 'w-7 h-7' }) => {
  return (
    <svg
      viewBox="0 0 64 64"
      fill="none"
      aria-hidden="true"
      className={className}
    >
      <defs>
        <linearGradient id="nfMoonGrad" x1="12" y1="8" x2="52" y2="56" gradientUnits="userSpaceOnUse">
          <stop offset="0%" stopColor="#E9D5FF" />
          <stop offset="50%" stopColor="#C77DFF" />
          <stop offset="100%" stopColor="#7C3AED" />
        </linearGradient>
      </defs>
      <circle cx="32" cy="32" r="28" fill="#120E21" stroke="#3B2660" strokeWidth="2" />
      <path
        d="M36.5 14C25.7 14.8 17.5 23.8 17.5 34.8C17.5 46.2 26.8 55.4 38.2 55.4C43.1 55.4 47.6 53.7 51.1 50.8C44.9 51.5 38.8 48.2 35.4 42.6C31.5 36.1 32.1 27.6 37.3 21.8C39.2 19.7 41.7 18.1 44.4 17.2C42 15.1 39.3 14.1 36.5 14Z"
        fill="url(#nfMoonGrad)"
      />
      <circle cx="46" cy="21" r="2.2" fill="#38BDF8" />
    </svg>
  );
};
