type FeedbackStateProps = {
  title: string;
  description?: string;
  tone?: 'neutral' | 'error' | 'success';
};

export function FeedbackState({ title, description, tone = 'neutral' }: FeedbackStateProps) {
  return (
    <div className={`feedback-state ${tone}`} role={tone === 'error' ? 'alert' : 'status'}>
      <strong>{title}</strong>
      {description && <p>{description}</p>}
    </div>
  );
}
