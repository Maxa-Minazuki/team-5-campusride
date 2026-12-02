import { useEffect, useRef, useState } from 'react';
import { api } from '../../api/client';
import { useI18n } from '../../i18n/I18nProvider';
import { ErrorNotice } from '../../components/ErrorNotice';
import { useAction } from './useAction';

const REASONS = ['UNSAFE_DRIVING', 'NO_SHOW', 'RUDE_BEHAVIOUR', 'FRAUD', 'OTHER'];

/** Modal form for reporting a trip participant. Escape or the backdrop closes it. */
export function ComplaintDialog({ tripId, person, onClose, onSent }) {
  const { t } = useI18n();
  const { busy, error, run } = useAction();
  const [reason, setReason] = useState('RUDE_BEHAVIOUR');
  const [comment, setComment] = useState('');
  const dialog = useRef(null);

  useEffect(() => {
    const node = dialog.current;
    node?.showModal?.();
    return () => node?.close?.();
  }, []);

  async function submit(event) {
    event.preventDefault();
    const saved = await run(() =>
      api.post(`/trips/${tripId}/complaints`, { reportedId: person.id, reason, comment: comment.trim() || null }),
    );
    if (saved) onSent(person.id);
  }

  return (
    <dialog
      ref={dialog}
      className="dialog"
      onCancel={onClose}
      onClick={(e) => e.target === dialog.current && onClose()}
      aria-labelledby="complaint-title"
    >
      <form className="stack dialog__body" onSubmit={submit}>
        <h2 id="complaint-title">{t('complaint.title', { name: person.fullName })}</h2>
        <fieldset className="reasons">
          <legend>{t('complaint.reason')}</legend>
          {REASONS.map((code) => (
            <label key={code} className={`reason ${reason === code ? 'is-on' : ''}`}>
              <input type="radio" name="reason" value={code} checked={reason === code} onChange={() => setReason(code)} />
              {t(`reason.${code}`)}
            </label>
          ))}
        </fieldset>
        <div className="field">
          <label htmlFor="complaint-comment">{t('complaint.comment')}</label>
          <textarea id="complaint-comment" className="textarea" maxLength={500} value={comment}
            onChange={(e) => setComment(e.target.value)} />
        </div>
        <p className="small muted">{t('complaint.hint')}</p>
        <ErrorNotice error={error} />
        <div className="row">
          <button className="btn btn--danger" disabled={busy}>{t('complaint.send')}</button>
          <button type="button" className="btn btn--ghost" onClick={onClose}>{t('complaint.cancel')}</button>
        </div>
      </form>
    </dialog>
  );
}
