import type { SVGProps } from 'react';

export interface SacredIconProps extends SVGProps<SVGSVGElement> {
  active?: boolean;
}

const BASE = {
  viewBox: '0 0 24 24',
  fill: 'none',
  stroke: 'currentColor',
  strokeLinecap: 'round' as const,
  strokeLinejoin: 'round' as const,
  'aria-hidden': true as const,
};

/** 1. Home — Serene Burmese Pagoda / Shrine (ပင်မ) */
export function PagodaHomeIcon({ active = false, className = 'w-5 h-5', ...props }: SacredIconProps) {
  return (
    <svg {...BASE} strokeWidth={active ? 1.85 : 1.6} className={className} {...props}>
      <path d="M12 2.5v2.2" />
      <circle cx="12" cy="2.4" r="0.65" fill="currentColor" stroke="none" />
      <path
        d="M12 4.8C10.5 7.4 8.4 9.5 7.2 12.2c-.6 1.4-1.2 2.6-2 3.3h13.6c-.8-.7-1.4-1.9-2-3.3C15.6 9.5 13.5 7.4 12 4.8Z"
        fill="currentColor"
        fillOpacity={active ? 0.22 : 0.1}
      />
      <path d="M9.6 8.9h4.8" strokeWidth={1.35} />
      <path d="M8.1 12h7.8" strokeWidth={1.35} />
      <path d="M4.2 18.2h15.6" />
      <path d="M3 20.8h18" />
      <path d="M10.4 15.5v2.7h3.2v-2.7" />
    </svg>
  );
}

/** 2. Library — Dharmachakra Audio Wheel (တရားတော်) */
export function DharmaAudioIcon({ active = false, className = 'w-5 h-5', ...props }: SacredIconProps) {
  return (
    <svg {...BASE} strokeWidth={active ? 1.85 : 1.6} className={className} {...props}>
      <circle cx="12" cy="12" r="7.8" fill="currentColor" fillOpacity={active ? 0.2 : 0.08} />
      <circle cx="12" cy="12" r="2.2" fill="currentColor" fillOpacity={active ? 0.38 : 0.16} />
      <path d="M12 2.2v7.6M12 14.2v7.6M2.2 12h7.6M14.2 12h7.6" />
      <path d="M5.1 5.1l5.3 5.3M13.6 13.6l5.3 5.3M18.9 5.1l-5.3 5.3M10.4 13.6l-5.3 5.3" strokeWidth={1.3} />
    </svg>
  );
}

/** 3. Sayadaw — Revered Sangha silhouette with subtle halo (ဆရာတော်) */
export function SanghaIcon({ active = false, className = 'w-5 h-5', ...props }: SacredIconProps) {
  return (
    <svg {...BASE} strokeWidth={active ? 1.85 : 1.6} className={className} {...props}>
      <path d="M6.4 9.5a5.6 5.6 0 0 1 11.2 0" strokeOpacity={active ? 0.85 : 0.45} strokeDasharray="2 2.2" />
      <circle cx="12" cy="8.9" r="3.1" fill="currentColor" fillOpacity={active ? 0.24 : 0.1} />
      <path
        d="M4.8 19.6c0-3.4 3.2-5.6 7.2-5.6s7.2 2.2 7.2 5.6"
        fill="currentColor"
        fillOpacity={active ? 0.2 : 0.08}
      />
      <path d="M8.6 14.7c1.6 1.8 4.4 2.8 7.5 3.1" strokeWidth={1.35} />
      <path d="M4.2 19.8h15.6" />
    </svg>
  );
}

/** 4. Saved / Bookmark — Ornate Lotus Ribbon (သိမ်းထား) */
export function SacredBookmarkIcon({ active = false, className = 'w-5 h-5', ...props }: SacredIconProps) {
  return (
    <svg {...BASE} strokeWidth={active ? 1.85 : 1.6} className={className} {...props}>
      <path
        d="M6.5 4.2A2.2 2.2 0 0 1 8.7 2h6.6a2.2 2.2 0 0 1 2.2 2.2v16.9l-5.5-3.8-5.5 3.8V4.2Z"
        fill="currentColor"
        fillOpacity={active ? 0.24 : 0.1}
      />
      <path d="M12 6.8c1.2 1.4 1.8 2.6 1.8 3.6a1.8 1.8 0 0 1-3.6 0c0-1 .6-2.2 1.8-3.6Z" strokeWidth={1.35} />
    </svg>
  );
}

/** 5. Settings — Blooming Lotus (ဆက်တင်) */
export function LotusSettingsIcon({ active = false, className = 'w-5 h-5', ...props }: SacredIconProps) {
  return (
    <svg {...BASE} strokeWidth={active ? 1.85 : 1.6} className={className} {...props}>
      <path
        d="M12 4.2c2 2.5 2.9 5 2.9 7.5 0 2-1.3 3.6-2.9 4.5-1.6-.9-2.9-2.5-2.9-4.5 0-2.5.9-5 2.9-7.5Z"
        fill="currentColor"
        fillOpacity={active ? 0.26 : 0.12}
      />
      <path
        d="M9.2 14.8C6.6 14 4.7 11.8 4.4 8.8c2.6.5 4.6 2 5.7 4.2"
        fill="currentColor"
        fillOpacity={active ? 0.16 : 0.06}
      />
      <path
        d="M14.8 14.8c2.6-.8 4.5-3 4.8-6-2.6.5-4.6 2-5.7 4.2"
        fill="currentColor"
        fillOpacity={active ? 0.16 : 0.06}
      />
      <path d="M2.8 14.6c2.5 2.5 5.8 3.5 9.2 3.5s6.7-1 9.2-3.5" />
      <path d="M6.2 20.1h11.6" strokeWidth={1.45} />
    </svg>
  );
}

/** 6. Search */
export function SacredSearchIcon({ className = 'w-4 h-4', ...props }: SacredIconProps) {
  return (
    <svg {...BASE} strokeWidth={1.7} className={className} {...props}>
      <circle cx="11" cy="11" r="6.8" fill="currentColor" fillOpacity={0.08} />
      <path d="M16 16l4.6 4.6" />
    </svg>
  );
}

/** 7. Play — Soft rounded sacred triangle */
export function SacredPlayIcon({ className = 'w-5 h-5', ...props }: SacredIconProps) {
  return (
    <svg {...BASE} strokeWidth={1.6} className={className} {...props}>
      <path
        d="M7.6 5.2c0-1.05 1.14-1.7 2.04-1.16l9.6 5.8c.87.52.87 1.8 0 2.32l-9.6 5.8c-.9.54-2.04-.11-2.04-1.16V5.2Z"
        fill="currentColor"
      />
    </svg>
  );
}

/** 8. Pause — Balanced soft rounded dual pillars */
export function SacredPauseIcon({ className = 'w-5 h-5', ...props }: SacredIconProps) {
  return (
    <svg {...BASE} strokeWidth={1.5} className={className} {...props}>
      <rect x="6.5" y="4.8" width="3.8" height="14.4" rx="1.6" fill="currentColor" />
      <rect x="13.7" y="4.8" width="3.8" height="14.4" rx="1.6" fill="currentColor" />
    </svg>
  );
}

/** 9. Previous Track */
export function SacredPrevIcon({ className = 'w-5 h-5', ...props }: SacredIconProps) {
  return (
    <svg {...BASE} strokeWidth={1.7} className={className} {...props}>
      <path d="M5.5 5.5v13" />
      <path
        d="M18.2 6.4c0-.9-1-1.45-1.76-.96l-7.5 4.8a1.15 1.15 0 0 0 0 1.94l7.5 4.8c.76.48 1.76-.06 1.76-.97V6.4Z"
        fill="currentColor"
        fillOpacity={0.18}
      />
    </svg>
  );
}

/** 10. Next Track */
export function SacredNextIcon({ className = 'w-5 h-5', ...props }: SacredIconProps) {
  return (
    <svg {...BASE} strokeWidth={1.7} className={className} {...props}>
      <path d="M18.5 5.5v13" />
      <path
        d="M5.8 6.4c0-.9 1-1.45 1.76-.96l7.5 4.8a1.15 1.15 0 0 1 0 1.94l-7.5 4.8c-.76.48-1.76-.06-1.76-.97V6.4Z"
        fill="currentColor"
        fillOpacity={0.18}
      />
    </svg>
  );
}

/** 11. Rewind 10s */
export function SacredRewindIcon({ className = 'w-5 h-5', ...props }: SacredIconProps) {
  return (
    <svg {...BASE} strokeWidth={1.65} className={className} {...props}>
      <path d="M7.5 4.8L4.2 7.7l3.3 2.9" />
      <path d="M4.8 7.7H13a6.5 6.5 0 1 1-6.2 8.4" />
    </svg>
  );
}

/** 12. Forward 10s */
export function SacredForwardIcon({ className = 'w-5 h-5', ...props }: SacredIconProps) {
  return (
    <svg {...BASE} strokeWidth={1.65} className={className} {...props}>
      <path d="M16.5 4.8l3.3 2.9-3.3 2.9" />
      <path d="M19.2 7.7H11a6.5 6.5 0 1 0 6.2 8.4" />
    </svg>
  );
}

/** 13. Favorite / Heart */
export function SacredHeartIcon({ active = false, className = 'w-4 h-4', ...props }: SacredIconProps) {
  return (
    <svg {...BASE} strokeWidth={1.7} className={className} {...props}>
      <path
        d="M12 20.1s-7.4-4.7-8.7-9.1C2.3 7.6 4.7 4.4 8 4.4c1.9 0 3.2 1 4 2.2.8-1.2 2.1-2.2 4-2.2 3.3 0 5.7 3.2 4.7 6.6-1.3 4.4-8.7 9.1-8.7 9.1Z"
        fill="currentColor"
        fillOpacity={active ? 0.92 : 0.1}
      />
    </svg>
  );
}

/** 14. Download */
export function SacredDownloadIcon({ className = 'w-4 h-4', ...props }: SacredIconProps) {
  return (
    <svg {...BASE} strokeWidth={1.7} className={className} {...props}>
      <path d="M12 3.8v10.8" />
      <path d="M7.8 10.8L12 15l4.2-4.2" />
      <path d="M4.2 16.4v1.8A2 2 0 0 0 6.2 20.2h11.6a2 2 0 0 0 2-2v-1.8" />
    </svg>
  );
}

/** 15. Share */
export function SacredShareIcon({ className = 'w-4 h-4', ...props }: SacredIconProps) {
  return (
    <svg {...BASE} strokeWidth={1.7} className={className} {...props}>
      <circle cx="17.5" cy="5.5" r="2.6" fill="currentColor" fillOpacity={0.2} />
      <circle cx="6.2" cy="12" r="2.6" fill="currentColor" fillOpacity={0.2} />
      <circle cx="17.5" cy="18.5" r="2.6" fill="currentColor" fillOpacity={0.2} />
      <path d="M8.5 10.7l6.6-3.9M8.5 13.3l6.6 3.9" />
    </svg>
  );
}

/** 16. Repeat (all / off) */
export function SacredRepeatIcon({ className = 'w-4 h-4', ...props }: SacredIconProps) {
  return (
    <svg {...BASE} strokeWidth={1.7} className={className} {...props}>
      <path d="M16.5 4l3 3-3 3" />
      <path d="M4.5 11V9.5A2.5 2.5 0 0 1 7 7h12.2" />
      <path d="M7.5 20l-3-3 3-3" />
      <path d="M19.5 13v1.5A2.5 2.5 0 0 1 17 17H4.8" />
    </svg>
  );
}

/** 16b. Repeat One */
export function SacredRepeatOneIcon({ className = 'w-4 h-4', ...props }: SacredIconProps) {
  return (
    <svg {...BASE} strokeWidth={1.7} className={className} {...props}>
      <path d="M16.5 4l3 3-3 3" />
      <path d="M4.5 11V9.5A2.5 2.5 0 0 1 7 7h12.2" />
      <path d="M7.5 20l-3-3 3-3" />
      <path d="M19.5 13v1.5A2.5 2.5 0 0 1 17 17H4.8" />
      <path d="M11.6 10.2l.9-.7v4.5" strokeWidth={1.65} />
    </svg>
  );
}

/** 17. Sleep Timer — Serene Crescent Moon & Star */
export function SacredSleepIcon({ className = 'w-4 h-4', ...props }: SacredIconProps) {
  return (
    <svg {...BASE} strokeWidth={1.7} className={className} {...props}>
      <path
        d="M19.5 14.2A7.8 7.8 0 0 1 9.8 4.5a7.9 7.9 0 1 0 9.7 9.7Z"
        fill="currentColor"
        fillOpacity={0.2}
      />
      <path d="M17.2 5.2v2.4M16 6.4h2.4" strokeWidth={1.45} />
    </svg>
  );
}

/** 18. Playback Speed — Refined Dial Gauge */
export function SacredSpeedIcon({ className = 'w-4 h-4', ...props }: SacredIconProps) {
  return (
    <svg {...BASE} strokeWidth={1.7} className={className} {...props}>
      <path d="M4.6 17.5a8.5 8.5 0 1 1 14.8 0" fill="currentColor" fillOpacity={0.1} />
      <path d="M12 14.2l3.8-4.4" />
      <circle cx="12" cy="14.5" r="1.4" fill="currentColor" />
      <path d="M6.2 19h11.6" strokeWidth={1.4} />
    </svg>
  );
}

/** 19. Volume */
export function SacredVolumeIcon({ className = 'w-4 h-4', ...props }: SacredIconProps) {
  return (
    <svg {...BASE} strokeWidth={1.7} className={className} {...props}>
      <path
        d="M4.2 9.5h3.2l4.2-3.7v12.4l-4.2-3.7H4.2a1 1 0 0 1-1-1v-3a1 1 0 0 1 1-1Z"
        fill="currentColor"
        fillOpacity={0.18}
      />
      <path d="M15.2 9.1a4.2 4.2 0 0 1 0 5.8" />
      <path d="M17.9 6.6a7.6 7.6 0 0 1 0 10.8" strokeOpacity={0.7} />
    </svg>
  );
}

/** 19b. Mute */
export function SacredMuteIcon({ className = 'w-4 h-4', ...props }: SacredIconProps) {
  return (
    <svg {...BASE} strokeWidth={1.7} className={className} {...props}>
      <path
        d="M4.2 9.5h3.2l4.2-3.7v12.4l-4.2-3.7H4.2a1 1 0 0 1-1-1v-3a1 1 0 0 1 1-1Z"
        fill="currentColor"
        fillOpacity={0.12}
      />
      <path d="M15.4 9.6l4.8 4.8M20.2 9.6l-4.8 4.8" />
    </svg>
  );
}

/** 20. Queue / Playlist */
export function SacredQueueIcon({ className = 'w-5 h-5', ...props }: SacredIconProps) {
  return (
    <svg {...BASE} strokeWidth={1.7} className={className} {...props}>
      <path d="M4 6.5h12M4 11.5h12M4 16.5h7.5" />
      <circle cx="17.5" cy="17" r="2.2" fill="currentColor" fillOpacity={0.22} />
      <path d="M19.7 17v-6.2l2-1" />
    </svg>
  );
}

/** 21. More Options */
export function SacredMoreIcon({ className = 'w-5 h-5', ...props }: SacredIconProps) {
  return (
    <svg {...BASE} strokeWidth={1.5} className={className} {...props}>
      <circle cx="6" cy="12" r="1.4" fill="currentColor" stroke="none" />
      <circle cx="12" cy="12" r="1.4" fill="currentColor" stroke="none" />
      <circle cx="18" cy="12" r="1.4" fill="currentColor" stroke="none" />
    </svg>
  );
}

/** 22. Back */
export function SacredBackIcon({ className = 'w-5 h-5', ...props }: SacredIconProps) {
  return (
    <svg {...BASE} strokeWidth={1.75} className={className} {...props}>
      <path d="M15 5.5L8.5 12l6.5 6.5" />
    </svg>
  );
}

/** 23. Collapse (Chevron Down) */
export function SacredChevronDownIcon({ className = 'w-5 h-5', ...props }: SacredIconProps) {
  return (
    <svg {...BASE} strokeWidth={1.75} className={className} {...props}>
      <path d="M5.5 9l6.5 6.5L18.5 9" />
    </svg>
  );
}

/** 24. Expand (Chevron Up) */
export function SacredChevronUpIcon({ className = 'w-5 h-5', ...props }: SacredIconProps) {
  return (
    <svg {...BASE} strokeWidth={1.75} className={className} {...props}>
      <path d="M5.5 15L12 8.5l6.5 6.5" />
    </svg>
  );
}

/** 25. Close (X) */
export function SacredCloseIcon({ className = 'w-4 h-4', ...props }: SacredIconProps) {
  return (
    <svg {...BASE} strokeWidth={1.75} className={className} {...props}>
      <path d="M6.5 6.5l11 11M17.5 6.5l-11 11" />
    </svg>
  );
}

/** Category-specific sacred duotone SVG icons for the 8 canonical Dhamma categories */
export function CategorySacredIcon({
  categoryKey,
  className = 'w-5 h-5',
}: {
  categoryKey: string;
  className?: string;
}) {
  const key = categoryKey.toLowerCase();

  if (key.includes('meditation') || key.includes('တရားထိုင်')) {
    return <LotusSettingsIcon active className={className} />;
  }

  if (key.includes('vipassana') || key.includes('ဝိပဿနာ')) {
    return (
      <svg {...BASE} strokeWidth={1.65} className={className}>
        <path
          d="M12 3.2c2.1 2.4 3.2 4.3 3.2 6.1a3.2 3.2 0 1 1-6.4 0c0-1.8 1.1-3.7 3.2-6.1Z"
          fill="currentColor"
          fillOpacity={0.25}
        />
        <path
          d="M5.5 14.5h13a1 1 0 0 1 .9 1.4 6.8 6.8 0 0 1-12.8 0 1 1 0 0 1 .9-1.4Z"
          fill="currentColor"
          fillOpacity={0.14}
        />
        <path d="M8.5 20.5h7" />
      </svg>
    );
  }

  if (key.includes('magga') || key.includes('path') || key.includes('မဂ်ဖိုလ်')) {
    return <DharmaAudioIcon active className={className} />;
  }

  if (key.includes('satipatthana') || key.includes('သတိပဋ္ဌာန်')) {
    return (
      <svg {...BASE} strokeWidth={1.65} className={className}>
        <path
          d="M2.6 12s3.7-5.8 9.4-5.8S21.4 12 21.4 12s-3.7 5.8-9.4 5.8S2.6 12 2.6 12Z"
          fill="currentColor"
          fillOpacity={0.13}
        />
        <circle cx="12" cy="12" r="2.8" fill="currentColor" fillOpacity={0.28} />
        <path d="M12 2.8v1.6M6.8 4.4l1 1.2M17.2 4.4l-1 1.2" strokeWidth={1.35} />
      </svg>
    );
  }

  if (key.includes('abhidhamma') || key.includes('paritta') || key.includes('အဘိဓမ္မာ')) {
    return (
      <svg {...BASE} strokeWidth={1.65} className={className}>
        <rect x="3.2" y="7" width="17.6" height="5.2" rx="2.2" fill="currentColor" fillOpacity={0.2} />
        <rect x="3.2" y="12.2" width="17.6" height="5.2" rx="2.2" fill="currentColor" fillOpacity={0.1} />
        <circle cx="8" cy="9.6" r="0.85" fill="currentColor" stroke="none" />
        <circle cx="16" cy="9.6" r="0.85" fill="currentColor" stroke="none" />
        <path d="M8 12.2v5.2M16 12.2v5.2" strokeWidth={1.25} />
      </svg>
    );
  }

  if (key.includes('daily') || key.includes('နေ့စဉ်')) {
    return (
      <svg {...BASE} strokeWidth={1.65} className={className}>
        <path d="M6.8 15.8a5.2 5.2 0 1 1 10.4 0" fill="currentColor" fillOpacity={0.22} />
        <path d="M12 4.2v2.4M5.6 7.5l1.7 1.7M18.4 7.5l-1.7 1.7M3.2 15.8h17.6M6.4 19.2h11.2" />
      </svg>
    );
  }

  if (key.includes('retreat') || key.includes('စခန်း')) {
    return (
      <svg {...BASE} strokeWidth={1.65} className={className}>
        <path
          d="M12 2.8c.9 2.2 6.8 4.6 6.8 10.2 0 3.4-2.8 5.5-6.8 5.5s-6.8-2.1-6.8-5.5C5.2 7.4 11.1 5 12 2.8Z"
          fill="currentColor"
          fillOpacity={0.22}
        />
        <path d="M12 6.6v14.6M12 11.4l3-2.1M12 14.6l-3.2-2.2" strokeWidth={1.35} />
      </svg>
    );
  }

  return (
    <svg {...BASE} strokeWidth={1.65} className={className}>
      <circle cx="12" cy="12" r="2.6" fill="currentColor" fillOpacity={0.3} />
      <path d="M8.1 8.1a5.5 5.5 0 0 0 0 7.8M15.9 8.1a5.5 5.5 0 0 1 0 7.8" />
      <path d="M5.2 5.2a9.6 9.6 0 0 0 0 13.6M18.8 5.2a9.6 9.6 0 0 1 0 13.6" strokeOpacity={0.65} />
    </svg>
  );
}
