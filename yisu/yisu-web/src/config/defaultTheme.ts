export interface ButtonPreset {
  backgroundColor: string
  color: string
  borderColor?: string
  borderWidth?: string
  borderStyle?: string
  borderRadius?: string
  padding?: string
  fontSize?: string
  fontWeight?: string
  boxShadow?: string
  hoverBackgroundColor?: string
  hoverTransform?: string
  hoverColor?: string
  hoverBorderColor?: string
}

export interface ThemeConfig {
  preset: string
  cssVars: Record<string, string>
  buttons: Record<string, ButtonPreset>
}

export const defaultTheme: ThemeConfig = {
  preset: 'default-blue',
  cssVars: {
    '--primary': '#1D4ED8',
    '--primary-dark': '#1E3A8A',
    '--primary-light': '#3B82F6',
    '--accent': '#0EA5E9',
    '--accent-2': '#06B6D4',
    '--gold': '#F59E0B',
    '--success': '#10B981',
    '--danger': '#EF4444',
    '--text-primary': '#0F172A',
    '--text-secondary': '#475569',
    '--text-muted': '#94A3B8',
    '--text-white': '#FFFFFF',
    '--bg-primary': '#FFFFFF',
    '--bg-secondary': '#F8FAFC',
    '--bg-dark': '#0F172A',
    '--bg-dark-2': '#1E293B',
    '--bg-dark-3': '#334155',
    '--bg-card': '#FFFFFF',
    '--bg-hover': '#F1F5F9',
    '--border-color': '#E2E8F0',
    '--border-light': '#F1F5F9',
    '--radius-sm': '6px',
    '--radius-md': '12px',
    '--radius-lg': '20px',
    '--shadow-sm': '0 1px 3px rgba(0,0,0,.08), 0 1px 2px rgba(0,0,0,.06)',
    '--shadow-md': '0 4px 16px rgba(0,0,0,.10), 0 2px 6px rgba(0,0,0,.06)',
    '--shadow-lg': '0 10px 40px rgba(0,0,0,.12), 0 4px 12px rgba(0,0,0,.08)',
    '--shadow-xl': '0 20px 60px rgba(0,0,0,.16)',
    '--shadow-blue': '0 8px 32px rgba(29,78,216,.25)',
    '--transition-fast': '0.15s ease',
    '--transition-normal': '0.25s cubic-bezier(.4,0,.2,1)',
  },
  buttons: {
    primary: {
      backgroundColor: 'linear-gradient(135deg, #1D4ED8, #3B82F6)',
      color: '#FFFFFF',
      borderColor: 'transparent',
      borderWidth: '2px',
      borderStyle: 'solid',
      borderRadius: '6px',
      padding: '10px 22px',
      fontSize: '0.92rem',
      fontWeight: '600',
      boxShadow: '0 8px 32px rgba(29,78,216,.25)',
      hoverBackgroundColor: 'linear-gradient(135deg, #1E3A8A, #1D4ED8)',
      hoverTransform: 'translateY(-2px)',
      hoverColor: '#FFFFFF',
      hoverBorderColor: 'transparent',
    },
    outline: {
      backgroundColor: 'transparent',
      color: '#1D4ED8',
      borderColor: '#1D4ED8',
      borderWidth: '2px',
      borderStyle: 'solid',
      borderRadius: '6px',
      padding: '10px 22px',
      fontSize: '0.92rem',
      fontWeight: '600',
      boxShadow: 'none',
      hoverBackgroundColor: '#1D4ED8',
      hoverTransform: 'translateY(-2px)',
      hoverColor: '#FFFFFF',
      hoverBorderColor: '#1D4ED8',
    },
    ghost: {
      backgroundColor: 'transparent',
      color: '#475569',
      borderColor: '#E2E8F0',
      borderWidth: '2px',
      borderStyle: 'solid',
      borderRadius: '6px',
      padding: '10px 22px',
      fontSize: '0.92rem',
      fontWeight: '600',
      boxShadow: 'none',
      hoverBackgroundColor: '#F1F5F9',
      hoverTransform: 'translateY(-1px)',
      hoverColor: '#1D4ED8',
      hoverBorderColor: '#1D4ED8',
    },
    white: {
      backgroundColor: '#FFFFFF',
      color: '#1D4ED8',
      borderColor: '#FFFFFF',
      borderWidth: '2px',
      borderStyle: 'solid',
      borderRadius: '6px',
      padding: '10px 22px',
      fontSize: '0.92rem',
      fontWeight: '600',
      boxShadow: '0 4px 16px rgba(0,0,0,0.1)',
      hoverBackgroundColor: '#F1F5F9',
      hoverTransform: 'translateY(-2px)',
      hoverColor: '#1D4ED8',
      hoverBorderColor: '#F1F5F9',
    },
    danger: {
      backgroundColor: '#DC2626',
      color: '#FFFFFF',
      borderColor: '#DC2626',
      borderWidth: '2px',
      borderStyle: 'solid',
      borderRadius: '6px',
      padding: '10px 22px',
      fontSize: '0.92rem',
      fontWeight: '600',
      boxShadow: '0 4px 16px rgba(220,38,38,0.25)',
      hoverBackgroundColor: '#B91C1C',
      hoverTransform: 'translateY(-2px)',
      hoverColor: '#FFFFFF',
      hoverBorderColor: '#B91C1C',
    },
  },
}
