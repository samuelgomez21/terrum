import terrumLogo from '../../../assets/branding/terrum-logo.jpeg';

type TerrumBrandProps = {
  context: 'public-header' | 'public-footer' | 'admin-login' | 'admin-sidebar';
};

export function TerrumBrand({ context }: TerrumBrandProps) {
  const isAdminContext = context === 'admin-login' || context === 'admin-sidebar';
  const showBrandText = context !== 'public-footer';

  return (
    <span className={`terrum-brand terrum-brand--${context}`}>
      <span className="terrum-brand__image-shell">
        <img src={terrumLogo} alt="Logo de Terrum Inversiones" />
      </span>
      {showBrandText && (
        <span className="terrum-brand__text">
          <strong>Terrum Inversiones</strong>
          <small>{isAdminContext ? 'Administración' : 'Lotes campestres'}</small>
        </span>
      )}
    </span>
  );
}
