import { useEffect, useState } from 'react';
import { getInitials, isAllowedImageUrl } from '../lib/mediaAssets';
import { SanghaIcon } from './SacredIcons';

interface TeacherAvatarProps {
  name: string;
  photoUrl?: string;
  size?: 'sm' | 'md' | 'lg' | 'xl';
  shape?: 'circle' | 'portrait';
  className?: string;
}

const SIZE_CLASSES: Record<'sm' | 'md' | 'lg' | 'xl', string> = {
  sm: 'w-11 h-11 text-xs',
  md: 'w-20 h-20 text-base',
  lg: 'w-28 h-28 text-xl',
  xl: 'w-32 h-32 sm:w-36 sm:h-36 text-2xl',
};

const ICON_SIZES: Record<'sm' | 'md' | 'lg' | 'xl', string> = {
  sm: 'w-5 h-5',
  md: 'w-9 h-9',
  lg: 'w-12 h-12',
  xl: 'w-14 h-14',
};

export function TeacherAvatar({
  name,
  photoUrl,
  size = 'md',
  shape = 'circle',
  className = '',
}: TeacherAvatarProps) {
  const [failed, setFailed] = useState(false);

  useEffect(() => {
    setFailed(false);
  }, [photoUrl]);

  const hasPhoto = Boolean(photoUrl && isAllowedImageUrl(photoUrl) && !failed);
  const radiusClass = shape === 'circle' ? 'rounded-full' : 'rounded-2xl';

  return (
    <div
      className={`relative overflow-hidden shrink-0 ${radiusClass} ${SIZE_CLASSES[size]} bg-gradient-to-br from-[#F7F1E4] via-[#EAE0CC] to-[#DBCBAD] ring-1 ring-[#AD8037]/35 shadow-[inset_0_1px_0_rgba(255,255,255,0.85)] flex flex-col items-center justify-center ${className}`}
    >
      {hasPhoto ? (
        <img
          src={photoUrl}
          alt={name}
          referrerPolicy="no-referrer"
          loading="lazy"
          draggable={false}
          onError={() => setFailed(true)}
          className="w-full h-full object-cover object-top"
        />
      ) : (
        <div className="flex flex-col items-center justify-center text-[#8B6220] select-none">
          <SanghaIcon active className={`${ICON_SIZES[size]} opacity-85`} />
          {size !== 'sm' && (
            <span className="mt-1 text-[11px] font-semibold tracking-tight text-[#6E553C] leading-none">
              {getInitials(name)}
            </span>
          )}
        </div>
      )}
    </div>
  );
}
