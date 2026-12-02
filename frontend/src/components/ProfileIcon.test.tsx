import { fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, expect, test, vi } from 'vitest'
import { ApiError } from '../api/errors'
import { removeIcon, updateProfile, uploadIcon, type Profile } from '../api/users'
import ProfileEditDialog from './ProfileEditDialog'
import UserAvatar from './UserAvatar'

vi.mock('../api/users', () => ({ updateProfile: vi.fn(), uploadIcon: vi.fn(), removeIcon: vi.fn() }))

const updateProfileMock = vi.mocked(updateProfile)
const uploadIconMock = vi.mocked(uploadIcon)
const removeIconMock = vi.mocked(removeIcon)

// サンプルは、すべて架空。画像は、テストの中で作る
function profile(extra: Partial<Profile> = {}): Profile {
  return {
    id: 1,
    username: 'demo_user',
    displayName: 'デモ',
    bio: '自己紹介',
    iconUrl: null,
    followingCount: 0,
    followerCount: 0,
    followedByMe: false,
    ...extra,
  }
}

const OLD_ICON = 'https://images.example/icons/old.png'
const png = new File(['dummy'], 'sample.png', { type: 'image/png' })

beforeEach(() => {
  updateProfileMock.mockReset()
  uploadIconMock.mockReset()
  removeIconMock.mockReset()
  // jsdom には、仮の URL を作る機能がないので、代役を置く
  URL.createObjectURL = vi.fn(() => 'blob:preview')
  URL.revokeObjectURL = vi.fn()
})

function openDialog(p: Profile) {
  const onSaved = vi.fn()
  const onClose = vi.fn()
  render(<ProfileEditDialog open profile={p} onClose={onClose} onSaved={onSaved} />)
  const dialog = screen.getByRole('dialog', { name: 'プロフィールを編集' })
  return { dialog, onSaved, onClose, save: within(dialog).getByRole('button', { name: '保存' }) }
}

test('画像があれば画像、なければ表示名の頭文字を出す', () => {
  const { container, rerender } = render(<UserAvatar displayName="デモ" iconUrl={OLD_ICON} />)
  expect(container.querySelector('img')).toHaveAttribute('src', OLD_ICON)

  rerender(<UserAvatar displayName="デモ" iconUrl={null} />)
  expect(container.querySelector('img')).toBeNull()
  expect(screen.getByText('デ')).toBeInTheDocument()
})

test('画像を選ぶと保存でき、アイコンだけ送る（文字は変えていないので、送らない）', async () => {
  const user = userEvent.setup({ applyAccept: false })
  const saved = profile({ iconUrl: 'https://images.example/icons/new.png' })
  uploadIconMock.mockResolvedValue(saved)
  const { dialog, onSaved, onClose, save } = openDialog(profile())
  expect(save).toBeDisabled()

  await user.upload(within(dialog).getByLabelText('画像ファイル'), png)
  expect(within(dialog).getByRole('img', { name: '選んだ画像のプレビュー' })).toBeInTheDocument()
  await user.click(save)

  await waitFor(() => expect(onClose).toHaveBeenCalled())
  expect(uploadIconMock).toHaveBeenCalledWith('demo_user', png)
  expect(updateProfileMock).not.toHaveBeenCalled()
  expect(onSaved).toHaveBeenCalledWith(saved)
})

test('画像と文字を一緒に変えると、アイコン → 文字の順に送り、最後の返事を画面へ渡す', async () => {
  const user = userEvent.setup({ applyAccept: false })
  const afterIcon = profile({ iconUrl: 'https://images.example/icons/new.png' })
  const afterText = { ...afterIcon, displayName: '新しい名前' }
  uploadIconMock.mockResolvedValue(afterIcon)
  updateProfileMock.mockResolvedValue(afterText)
  const { dialog, onSaved, save } = openDialog(profile())

  await user.upload(within(dialog).getByLabelText('画像ファイル'), png)
  fireEvent.change(within(dialog).getByLabelText('表示名'), { target: { value: '新しい名前' } })
  await user.click(save)

  await waitFor(() => expect(onSaved).toHaveBeenCalledTimes(2))
  expect(onSaved.mock.calls).toEqual([[afterIcon], [afterText]])
  expect(uploadIconMock.mock.invocationCallOrder[0]).toBeLessThan(updateProfileMock.mock.invocationCallOrder[0])
})

test('今のアイコンを外して保存すると、外す API を呼ぶ。「外すのをやめる」で、保存できない状態に戻る', async () => {
  const user = userEvent.setup()
  const saved = profile()
  removeIconMock.mockResolvedValue(saved)
  const { dialog, onSaved, onClose, save } = openDialog(profile({ iconUrl: OLD_ICON }))

  await user.click(within(dialog).getByRole('button', { name: '今のアイコンを外す' }))
  expect(save).toBeEnabled()
  await user.click(within(dialog).getByRole('button', { name: '外すのをやめる' }))
  expect(save).toBeDisabled()

  await user.click(within(dialog).getByRole('button', { name: '今のアイコンを外す' }))
  await user.click(save)

  await waitFor(() => expect(onClose).toHaveBeenCalled())
  expect(removeIconMock).toHaveBeenCalledWith('demo_user')
  expect(onSaved).toHaveBeenCalledWith(saved)
})

test('アイコンの保存に失敗したら、閉じずに理由を出し、文字は送らない', async () => {
  const user = userEvent.setup({ applyAccept: false })
  uploadIconMock.mockRejectedValue(new ApiError(503, '画像を保存できませんでした'))
  const { dialog, onSaved, onClose, save } = openDialog(profile())

  await user.upload(within(dialog).getByLabelText('画像ファイル'), png)
  fireEvent.change(within(dialog).getByLabelText('表示名'), { target: { value: '新しい名前' } })
  await user.click(save)

  expect(await within(dialog).findByText('画像を保存できませんでした')).toBeInTheDocument()
  expect(onClose).not.toHaveBeenCalled()
  expect(onSaved).not.toHaveBeenCalled()
  expect(updateProfileMock).not.toHaveBeenCalled()
})
