import { useEffect, useRef, useState } from 'react';
import { useForm } from 'react-hook-form';
import { useNavigate, useParams } from 'react-router-dom';
import { ImagePlus, Star, X } from 'lucide-react';
import PageHeader from '../../components/common/PageHeader';
import SafeImage from '../../components/common/SafeImage';
import LoadingSpinner from '../../components/common/LoadingSpinner';
import EmptyState, { ErrorState } from '../../components/common/EmptyState';
import useFetch from '../../hooks/useFetch';
import { listingService } from '../../services';
import { useToast } from '../../context/ToastContext';
import { CONDITIONS } from '../../utils/constants';
import { getErrorMessage } from '../../utils/format';

const MAX_IMAGES = 8;
const MAX_MB = 5;
const ALLOWED = ['image/jpeg', 'image/png', 'image/webp', 'image/gif'];

/** One form for both "Add new listing" (/listings/new) and "Edit listing" (/listings/:id/edit). */
export default function ListingForm() {
  const { id } = useParams();
  const editing = Boolean(id);
  const navigate = useNavigate();
  const toast = useToast();
  const fileInput = useRef(null);
  const [images, setImages] = useState([]);
  const [uploading, setUploading] = useState(false);
  const [imageError, setImageError] = useState('');
  const [busy, setBusy] = useState(false);

  const categories = useFetch(() => listingService.categories());
  const existing = useFetch(() => (editing ? listingService.get(id) : Promise.resolve(null)), [id]);

  const { register, handleSubmit, reset, watch, setValue, formState: { errors } } = useForm({
    defaultValues: { title: '', description: '', categoryId: '', price: '', originalPrice: '', condition: 'GOOD', location: '' },
  });
  const condition = watch('condition');
  const description = watch('description');

  useEffect(() => {
    const l = existing.data;
    if (!l) return;
    reset({
      title: l.title, description: l.description, categoryId: String(l.categoryId), price: l.price,
      originalPrice: l.originalPrice ?? '', condition: l.condition, location: l.location,
    });
    setImages(l.images);
  }, [existing.data, reset]);

  const onFiles = async (e) => {
    const files = Array.from(e.target.files || []);
    e.target.value = '';
    if (files.length === 0) return;
    if (images.length + files.length > MAX_IMAGES) { setImageError(`You can add up to ${MAX_IMAGES} images.`); return; }
    const bad = files.find((f) => !ALLOWED.includes(f.type) || f.size > MAX_MB * 1024 * 1024);
    if (bad) { setImageError(`Only JPG, PNG, WEBP or GIF images up to ${MAX_MB} MB are allowed.`); return; }
    setImageError('');
    setUploading(true);
    try {
      const urls = await listingService.uploadImages(files);
      setImages((prev) => [...prev, ...urls]);
    } catch (err) {
      setImageError(getErrorMessage(err));
    } finally {
      setUploading(false);
    }
  };

  const makePrimary = (index) => setImages((prev) => [prev[index], ...prev.filter((_, i) => i !== index)]);
  const removeImage = (index) => setImages((prev) => prev.filter((_, i) => i !== index));

  const submit = async (values) => {
    if (images.length === 0) { setImageError('Please add at least one image.'); return; }
    const payload = {
      title: values.title,
      description: values.description,
      categoryId: Number(values.categoryId),
      price: Number(values.price),
      originalPrice: values.originalPrice === '' ? null : Number(values.originalPrice),
      condition: values.condition,
      location: values.location,
      imageUrls: images,
    };
    setBusy(true);
    try {
      const saved = editing ? await listingService.update(id, payload) : await listingService.create(payload);
      toast.success(editing ? 'Listing updated.' : 'Your listing is live!');
      navigate(`/listings/${saved.id}`);
    } catch (err) {
      toast.error(getErrorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  if (editing && existing.loading) return <LoadingSpinner />;
  if (editing && existing.error) return <ErrorState message={existing.error} onRetry={existing.reload} />;
  if (editing && existing.data && !existing.data.owner) {
    return <EmptyState title="Not your listing" message="You can only edit listings you created." actionLabel="My listings" actionTo="/my-listings" />;
  }

  return (
    <>
      <PageHeader title={editing ? 'Edit listing' : 'Add new listing'}
        subtitle="Clear photos and an honest description help your item sell faster." />

      <form className="card listing-form" onSubmit={handleSubmit(submit)} noValidate>
        <section className="field">
          <span className="filter-label">Photos ({images.length}/{MAX_IMAGES})</span>
          <div className="upload-grid">
            {images.map((src, i) => (
              <div key={`${src}-${i}`} className={`upload-tile ${i === 0 ? 'primary' : ''}`}>
                <SafeImage src={src} alt={`Upload ${i + 1}`} />
                {i === 0 ? <span className="primary-tag">Cover</span> : (
                  <button type="button" className="tile-btn star" onClick={() => makePrimary(i)} title="Make cover photo"><Star size={14} /></button>
                )}
                <button type="button" className="tile-btn remove" onClick={() => removeImage(i)} aria-label="Remove image"><X size={14} /></button>
              </div>
            ))}
            {images.length < MAX_IMAGES && (
              <button type="button" className="upload-add" onClick={() => fileInput.current?.click()} disabled={uploading}>
                <ImagePlus size={26} />
                <span>{uploading ? 'Uploading...' : 'Add photos'}</span>
              </button>
            )}
          </div>
          <input ref={fileInput} type="file" accept="image/jpeg,image/png,image/webp,image/gif" multiple hidden onChange={onFiles} />
          {imageError && <span className="field-error">{imageError}</span>}
          <span className="faint">The first photo is the cover. JPG, PNG, WEBP or GIF, up to {MAX_MB} MB each.</span>
        </section>

        <div className="field">
          <label htmlFor="lf-title">Title</label>
          <input id="lf-title" type="text" maxLength={150} placeholder="e.g. iPhone 13 128GB Midnight" {...register('title', {
            required: 'Title is required',
            minLength: { value: 5, message: 'Title must be at least 5 characters' },
            maxLength: { value: 150, message: 'Title can be up to 150 characters' },
          })} />
          {errors.title && <span className="field-error">{errors.title.message}</span>}
        </div>

        <div className="field">
          <label htmlFor="lf-desc">Description</label>
          <textarea id="lf-desc" rows={6} maxLength={2000} placeholder="Age, usage, defects, what is included in the box..." {...register('description', {
            required: 'Description is required',
            minLength: { value: 20, message: 'Description must be at least 20 characters' },
            maxLength: { value: 2000, message: 'Description can be up to 2000 characters' },
          })} />
          <span className="faint right">{description.length}/2000</span>
          {errors.description && <span className="field-error">{errors.description.message}</span>}
        </div>

        <div className="grid-2">
          <div className="field">
            <label htmlFor="lf-cat">Category</label>
            <select id="lf-cat" {...register('categoryId', { required: 'Please select a category' })}>
              <option value="">Select a category</option>
              {(categories.data || []).map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
            </select>
            {errors.categoryId && <span className="field-error">{errors.categoryId.message}</span>}
          </div>
          <div className="field">
            <label htmlFor="lf-loc">Location (city)</label>
            <input id="lf-loc" type="text" placeholder="e.g. Mumbai" {...register('location', {
              required: 'Location is required', maxLength: { value: 100, message: 'Location is too long' },
            })} />
            {errors.location && <span className="field-error">{errors.location.message}</span>}
          </div>
        </div>

        <div className="grid-2">
          <div className="field">
            <label htmlFor="lf-price">Selling price (INR)</label>
            <input id="lf-price" type="number" step="0.01" min="1" {...register('price', {
              required: 'Price is required',
              min: { value: 1, message: 'Price must be at least 1' },
              validate: (v) => /^\d+(\.\d{1,2})?$/.test(String(v)) || 'Use at most 2 decimal places',
            })} />
            {errors.price && <span className="field-error">{errors.price.message}</span>}
          </div>
          <div className="field">
            <label htmlFor="lf-orig">Original price (optional)</label>
            <input id="lf-orig" type="number" step="0.01" min="1" {...register('originalPrice', {
              validate: (v) => {
                if (v === '' || v === null || v === undefined) return true;
                if (Number(v) < 1) return 'Original price must be at least 1';
                return Number(v) >= Number(watch('price') || 0) || 'Original price cannot be lower than the selling price';
              },
            })} />
            {errors.originalPrice && <span className="field-error">{errors.originalPrice.message}</span>}
          </div>
        </div>

        <div className="field">
          <span className="filter-label">Condition</span>
          <div className="chip-row">
            {CONDITIONS.map((c) => (
              <button key={c.value} type="button" className={`chip ${condition === c.value ? 'active' : ''}`}
                onClick={() => setValue('condition', c.value)} aria-pressed={condition === c.value}>
                {c.label}
              </button>
            ))}
          </div>
        </div>

        <div className="form-actions">
          <button type="button" className="btn btn-outline" onClick={() => navigate(-1)}>Cancel</button>
          <button className="btn btn-primary btn-lg" disabled={busy || uploading}>
            {busy ? 'Saving...' : editing ? 'Save changes' : 'Publish listing'}
          </button>
        </div>
      </form>
    </>
  );
}
