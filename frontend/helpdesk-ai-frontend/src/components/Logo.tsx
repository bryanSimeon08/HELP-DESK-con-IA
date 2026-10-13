/**
 * Logo de SmartHelp: engranaje minimalista + "S" de speech-bubble. Es SVG (no
 * imagen) para que escale nítido en cualquier tamaño y sirva de base para el favicon.
 */
const DIENTES = [0, 45, 90, 135, 180, 225, 270, 315];

interface LogoProps {
  // 'full' = ícono + wordmark. 'mark' = solo el ícono (favicon, avatar, espacios chicos).
  variant?: 'full' | 'mark';
  height?: number;
  className?: string;
}

export function Logo({ variant = 'full', height = 32, className = '' }: LogoProps) {
  return (
    <span className={`d-inline-flex align-items-center gap-2 sh-logo ${className}`}>
      <svg height={height} width={height} viewBox="0 0 100 100" aria-label="SmartHelp" role="img">
        {/* Dientes del engranaje */}
        {DIENTES.map((angulo) => (
          <rect
            key={angulo}
            x="45"
            y="9"
            width="10"
            height="15"
            rx="2.5"
            className="sh-logo-ring"
            transform={`rotate(${angulo} 50 50)`}
          />
        ))}

        {/* Cuerpo del engranaje (anillo) */}
        <circle cx="50" cy="50" r="30" className="sh-logo-disc" />
        <circle cx="50" cy="50" r="30" className="sh-logo-ring-stroke" />

        {/* "S" de speech-bubble */}
        <text x="50" y="65" textAnchor="middle" className="sh-logo-s">
          S
        </text>
        <path d="M38 66c-1.5 3.5-4 5.5-7 6.5 3.7.6 7.4-.4 9.5-2.8Z" className="sh-logo-tail" />
      </svg>

      {variant === 'full' && (
        <span className="brand-font fw-bold sh-logo-text" style={{ fontSize: height * 0.62 }}>
          <span className="sh-logo-smart">Smart</span>
          <span className="sh-logo-help">Help</span>
        </span>
      )}
    </span>
  );
}
